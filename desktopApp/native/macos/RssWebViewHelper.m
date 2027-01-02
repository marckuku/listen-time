#import <Cocoa/Cocoa.h>
#import <WebKit/WebKit.h>

static void EmitJsonEvent(NSDictionary *payload) {
    @autoreleasepool {
        NSError *err = nil;
        NSData *data = [NSJSONSerialization dataWithJSONObject:payload options:0 error:&err];
        if (!data || err) return;
        NSString *line = [[NSString alloc] initWithData:data encoding:NSUTF8StringEncoding];
        if (!line) return;
        @synchronized ([NSFileHandle fileHandleWithStandardOutput]) {
            fprintf(stdout, "%s\n", [line UTF8String]);
            fflush(stdout);
        }
    }
}

static BOOL IsSourceScheme(NSString *scheme) {
    if (!scheme) return NO;
    NSString *lower = [scheme lowercaseString];
    return [lower isEqualToString:@"legado"] || [lower isEqualToString:@"yuedu"];
}

static BOOL IsHttpScheme(NSString *scheme) {
    if (!scheme) return NO;
    NSString *lower = [scheme lowercaseString];
    return [lower isEqualToString:@"http"] || [lower isEqualToString:@"https"];
}

static BOOL IsJsonUrl(NSURL *url) {
    if (!url || !IsHttpScheme(url.scheme)) return NO;
    NSString *path = [[url path] lowercaseString];
    return path && [path hasSuffix:@".json"];
}

@interface RssWebViewController : NSObject <NSApplicationDelegate, NSWindowDelegate, WKNavigationDelegate, WKUIDelegate, WKScriptMessageHandler>
@property (nonatomic, strong) NSDictionary *config;
@property (nonatomic, strong) NSWindow *window;
@property (nonatomic, strong) WKWebView *webView;
@property (nonatomic, strong) NSButton *backButton;
@property (nonatomic, strong) NSButton *forwardButton;
@property (nonatomic, strong) NSButton *reloadButton;
@property (nonatomic, strong) NSButton *favoriteButton;
@property (nonatomic, strong) NSButton *browserButton;
@property (nonatomic, strong) NSTextField *titleLabel;
@property (nonatomic, strong) NSTextField *subtitleLabel;
@property (nonatomic, strong) NSView *progressTrack;
@property (nonatomic, strong) NSView *progressFill;
@property (nonatomic, strong) NSLayoutConstraint *progressWidthConstraint;
@property (nonatomic, strong) NSVisualEffectView *toastContainer;
@property (nonatomic, strong) NSTextField *toastLabel;
@property (nonatomic, strong) NSTimer *toastTimer;
@property (nonatomic, copy) NSString *initialUrl;
@property (nonatomic, copy) NSString *initialHtml;
@property (nonatomic, copy) NSString *baseUrl;
@property (nonatomic, copy) NSString *injectJs;
@property (nonatomic, assign) BOOL enableJs;
@property (nonatomic, assign) BOOL favorite;
@property (nonatomic, assign) BOOL canFavorite;
@property (nonatomic, assign) BOOL recordedRead;
@property (nonatomic, assign) BOOL isLoading;
@property (nonatomic, strong) NSDictionary *labels;
@end

@implementation RssWebViewController

- (instancetype)initWithConfig:(NSDictionary *)config {
    self = [super init];
    if (self) {
        _config = config;
        _initialUrl = [config[@"url"] isKindOfClass:[NSString class]] ? config[@"url"] : @"";
        _initialHtml = [config[@"html"] isKindOfClass:[NSString class]] ? config[@"html"] : nil;
        _baseUrl = [config[@"baseUrl"] isKindOfClass:[NSString class]] ? config[@"baseUrl"] : nil;
        _injectJs = [config[@"injectJs"] isKindOfClass:[NSString class]] ? config[@"injectJs"] : nil;
        _enableJs = [config[@"enableJs"] isKindOfClass:[NSNumber class]] ? [config[@"enableJs"] boolValue] : YES;
        _favorite = [config[@"favorite"] isKindOfClass:[NSNumber class]] ? [config[@"favorite"] boolValue] : NO;
        _canFavorite = [config[@"canFavorite"] isKindOfClass:[NSNumber class]] ? [config[@"canFavorite"] boolValue] : YES;
        _labels = [config[@"labels"] isKindOfClass:[NSDictionary class]] ? config[@"labels"] : @{};
    }
    return self;
}

- (NSString *)labelForKey:(NSString *)key fallback:(NSString *)fallback {
    id v = self.labels[key];
    return ([v isKindOfClass:[NSString class]] && [(NSString *)v length] > 0) ? (NSString *)v : fallback;
}

- (void)setupMenuBar {
    NSMenu *mainMenu = [[NSMenu alloc] initWithTitle:@""];

    NSMenuItem *appItem = [[NSMenuItem alloc] init];
    [mainMenu addItem:appItem];
    NSMenu *appMenu = [[NSMenu alloc] init];
    [appMenu addItemWithTitle:[self labelForKey:@"close" fallback:@"Close"] action:@selector(closeWindowAction:) keyEquivalent:@"w"];
    [appItem setSubmenu:appMenu];

    NSMenuItem *editItem = [[NSMenuItem alloc] init];
    [mainMenu addItem:editItem];
    NSMenu *editMenu = [[NSMenu alloc] initWithTitle:@"Edit"];
    [editMenu addItemWithTitle:@"Undo" action:@selector(undo:) keyEquivalent:@"z"];
    [editMenu addItemWithTitle:@"Redo" action:@selector(redo:) keyEquivalent:@"Z"];
    [editMenu addItem:[NSMenuItem separatorItem]];
    [editMenu addItemWithTitle:@"Cut" action:@selector(cut:) keyEquivalent:@"x"];
    [editMenu addItemWithTitle:@"Copy" action:@selector(copy:) keyEquivalent:@"c"];
    [editMenu addItemWithTitle:@"Paste" action:@selector(paste:) keyEquivalent:@"v"];
    [editMenu addItemWithTitle:@"Select All" action:@selector(selectAll:) keyEquivalent:@"a"];
    [editItem setSubmenu:editMenu];

    NSMenuItem *navItem = [[NSMenuItem alloc] init];
    [mainMenu addItem:navItem];
    NSMenu *navMenu = [[NSMenu alloc] initWithTitle:@"View"];
    [navMenu addItemWithTitle:[self labelForKey:@"refresh" fallback:@"Reload"] action:@selector(reloadAction:) keyEquivalent:@"r"];
    [navMenu addItemWithTitle:[self labelForKey:@"back" fallback:@"Back"] action:@selector(backAction:) keyEquivalent:@"["];
    [navMenu addItemWithTitle:[self labelForKey:@"forward" fallback:@"Forward"] action:@selector(forwardAction:) keyEquivalent:@"]"];
    [navItem setSubmenu:navMenu];

    [NSApp setMainMenu:mainMenu];
}

- (NSButton *)makeToolbarIconButton:(NSString *)symbolName fallbackText:(NSString *)fallback tooltip:(NSString *)tooltip action:(SEL)action {
    NSButton *btn = [[NSButton alloc] initWithFrame:NSMakeRect(0, 0, 30, 28)];
    btn.bezelStyle = NSBezelStyleTexturedRounded;
    btn.bordered = NO;
    btn.wantsLayer = YES;
    btn.layer.cornerRadius = 7.0;
    btn.target = self;
    btn.action = action;
    btn.toolTip = tooltip;
    if (@available(macOS 11.0, *)) {
        NSImage *img = [NSImage imageWithSystemSymbolName:symbolName accessibilityDescription:tooltip];
        if (img) {
            NSImageSymbolConfiguration *symCfg = [NSImageSymbolConfiguration configurationWithPointSize:13.5 weight:NSFontWeightMedium];
            btn.image = [img imageWithSymbolConfiguration:symCfg];
            btn.imagePosition = NSImageOnly;
        } else {
            btn.title = fallback;
        }
    } else {
        btn.title = fallback;
    }
    btn.translatesAutoresizingMaskIntoConstraints = NO;
    [NSLayoutConstraint activateConstraints:@[
        [btn.widthAnchor constraintEqualToConstant:30],
        [btn.heightAnchor constraintEqualToConstant:28]
    ]];
    return btn;
}

- (void)updateFavoriteButtonAppearance {
    if (!self.favoriteButton) return;
    NSString *tip = self.favorite
        ? [self labelForKey:@"unstar" fallback:@"Unstar"]
        : [self labelForKey:@"favorite" fallback:@"Favorite"];
    self.favoriteButton.toolTip = tip;
    if (@available(macOS 11.0, *)) {
        NSString *sym = self.favorite ? @"star.fill" : @"star";
        NSImage *img = [NSImage imageWithSystemSymbolName:sym accessibilityDescription:tip];
        if (img) {
            NSImageSymbolConfiguration *symCfg = [NSImageSymbolConfiguration configurationWithPointSize:13.5 weight:NSFontWeightMedium];
            self.favoriteButton.image = [img imageWithSymbolConfiguration:symCfg];
            self.favoriteButton.contentTintColor = self.favorite ? [NSColor systemOrangeColor] : [NSColor secondaryLabelColor];
        }
    } else {
        self.favoriteButton.title = self.favorite ? @"★" : @"☆";
    }
}

- (void)updateNavState {
    self.backButton.enabled = self.webView.canGoBack;
    self.forwardButton.enabled = self.webView.canGoForward;
    self.backButton.alphaValue = self.webView.canGoBack ? 1.0 : 0.35;
    self.forwardButton.alphaValue = self.webView.canGoForward ? 1.0 : 0.35;

    NSString *pageTitle = self.webView.title;
    if (pageTitle.length > 0) {
        self.titleLabel.stringValue = pageTitle;
        self.window.title = pageTitle;
    }
    NSURL *currentUrl = self.webView.URL;
    if (currentUrl && IsHttpScheme(currentUrl.scheme)) {
        self.subtitleLabel.stringValue = currentUrl.absoluteString;
        self.browserButton.enabled = YES;
        self.browserButton.alphaValue = 1.0;
    } else if (self.initialUrl.length > 0 && [self.initialUrl hasPrefix:@"http"]) {
        self.subtitleLabel.stringValue = self.initialUrl;
        self.browserButton.enabled = YES;
        self.browserButton.alphaValue = 1.0;
    } else {
        self.subtitleLabel.stringValue = @"";
        self.browserButton.enabled = NO;
        self.browserButton.alphaValue = 0.35;
    }
}

- (void)showToast:(NSString *)message isError:(BOOL)isError sticky:(BOOL)sticky {
    if (!message || message.length == 0) return;
    [self.toastTimer invalidate];
    self.toastTimer = nil;

    self.toastLabel.stringValue = message;
    self.toastLabel.textColor = isError ? [NSColor systemRedColor] : [NSColor labelColor];
    self.toastContainer.hidden = NO;
    [NSAnimationContext runAnimationGroup:^(NSAnimationContext *ctx) {
        ctx.duration = 0.18;
        self.toastContainer.animator.alphaValue = 1.0;
    } completionHandler:nil];

    if (!sticky) {
        __weak typeof(self) weakSelf = self;
        self.toastTimer = [NSTimer scheduledTimerWithTimeInterval:3.2 repeats:NO block:^(NSTimer * _Nonnull timer) {
            [NSAnimationContext runAnimationGroup:^(NSAnimationContext *ctx) {
                ctx.duration = 0.22;
                weakSelf.toastContainer.animator.alphaValue = 0.0;
            } completionHandler:^{
                if (weakSelf.toastContainer.alphaValue < 0.05) {
                    weakSelf.toastContainer.hidden = YES;
                }
            }];
        }];
    }
}

- (void)applicationDidFinishLaunching:(NSNotification *)notification {
    [self setupMenuBar];

    NSString *initialTitle = [self.config[@"title"] isKindOfClass:[NSString class]] && [self.config[@"title"] length] > 0
        ? self.config[@"title"]
        : @"Listen Time";

    NSRect frame = NSMakeRect(0, 0, 1060, 760);
    NSWindowStyleMask style = NSWindowStyleMaskTitled | NSWindowStyleMaskClosable | NSWindowStyleMaskMiniaturizable | NSWindowStyleMaskResizable;
    self.window = [[NSWindow alloc] initWithContentRect:frame styleMask:style backing:NSBackingStoreBuffered defer:NO];
    self.window.title = initialTitle;
    self.window.delegate = self;
    self.window.minSize = NSMakeSize(560, 420);
    self.window.releasedWhenClosed = NO;
    [self.window center];

    NSView *root = self.window.contentView;
    root.wantsLayer = YES;

    // Top native glass bar
    NSVisualEffectView *header = [[NSVisualEffectView alloc] initWithFrame:NSZeroRect];
    header.material = NSVisualEffectMaterialHeaderView;
    header.blendingMode = NSVisualEffectBlendingModeWithinWindow;
    header.state = NSVisualEffectStateFollowsWindowActiveState;
    header.translatesAutoresizingMaskIntoConstraints = NO;
    [root addSubview:header];

    self.backButton = [self makeToolbarIconButton:@"chevron.left" fallbackText:@"<" tooltip:[self labelForKey:@"back" fallback:@"Back"] action:@selector(backAction:)];
    self.forwardButton = [self makeToolbarIconButton:@"chevron.right" fallbackText:@">" tooltip:[self labelForKey:@"forward" fallback:@"Forward"] action:@selector(forwardAction:)];
    self.reloadButton = [self makeToolbarIconButton:@"arrow.clockwise" fallbackText:@"↻" tooltip:[self labelForKey:@"refresh" fallback:@"Refresh"] action:@selector(reloadAction:)];
    self.browserButton = [self makeToolbarIconButton:@"safari" fallbackText:@"↗" tooltip:[self labelForKey:@"openBrowser" fallback:@"Open in browser"] action:@selector(openBrowserAction:)];

    self.titleLabel = [NSTextField labelWithString:initialTitle];
    self.titleLabel.font = [NSFont systemFontOfSize:13.0 weight:NSFontWeightSemibold];
    self.titleLabel.lineBreakMode = NSLineBreakByTruncatingTail;
    self.titleLabel.translatesAutoresizingMaskIntoConstraints = NO;
    [self.titleLabel setContentCompressionResistancePriority:NSLayoutPriorityDefaultLow forOrientation:NSLayoutConstraintOrientationHorizontal];

    self.subtitleLabel = [NSTextField labelWithString:self.initialUrl ?: @""];
    self.subtitleLabel.font = [NSFont systemFontOfSize:11.0 weight:NSFontWeightRegular];
    self.subtitleLabel.textColor = [NSColor secondaryLabelColor];
    self.subtitleLabel.lineBreakMode = NSLineBreakByTruncatingMiddle;
    self.subtitleLabel.translatesAutoresizingMaskIntoConstraints = NO;
    [self.subtitleLabel setContentCompressionResistancePriority:NSLayoutPriorityDefaultLow forOrientation:NSLayoutConstraintOrientationHorizontal];

    NSStackView *titleStack = [NSStackView stackViewWithViews:@[self.titleLabel, self.subtitleLabel]];
    titleStack.orientation = NSUserInterfaceLayoutOrientationVertical;
    titleStack.alignment = NSLayoutAttributeLeading;
    titleStack.spacing = 1.0;
    titleStack.translatesAutoresizingMaskIntoConstraints = NO;

    NSMutableArray<NSView *> *barViews = [NSMutableArray arrayWithArray:@[self.backButton, self.forwardButton, self.reloadButton, titleStack]];
    if (self.canFavorite) {
        self.favoriteButton = [self makeToolbarIconButton:@"star" fallbackText:@"☆" tooltip:[self labelForKey:@"favorite" fallback:@"Favorite"] action:@selector(favoriteAction:)];
        [self updateFavoriteButtonAppearance];
        [barViews addObject:self.favoriteButton];
    }
    [barViews addObject:self.browserButton];

    NSStackView *bar = [NSStackView stackViewWithViews:barViews];
    bar.orientation = NSUserInterfaceLayoutOrientationHorizontal;
    bar.alignment = NSLayoutAttributeCenterY;
    bar.spacing = 8.0;
    bar.translatesAutoresizingMaskIntoConstraints = NO;
    [header addSubview:bar];

    // Divider + thin progress bar
    NSBox *divider = [[NSBox alloc] initWithFrame:NSZeroRect];
    divider.boxType = NSBoxSeparator;
    divider.translatesAutoresizingMaskIntoConstraints = NO;
    [root addSubview:divider];

    self.progressTrack = [[NSView alloc] initWithFrame:NSZeroRect];
    self.progressTrack.wantsLayer = YES;
    self.progressTrack.layer.backgroundColor = [NSColor clearColor].CGColor;
    self.progressTrack.translatesAutoresizingMaskIntoConstraints = NO;

    self.progressFill = [[NSView alloc] initWithFrame:NSZeroRect];
    self.progressFill.wantsLayer = YES;
    self.progressFill.layer.backgroundColor = [NSColor controlAccentColor].CGColor;
    self.progressFill.translatesAutoresizingMaskIntoConstraints = NO;
    [self.progressTrack addSubview:self.progressFill];
    self.progressWidthConstraint = [self.progressFill.widthAnchor constraintEqualToConstant:0];

    // Configure WKWebView
    WKWebViewConfiguration *wvConfig = [[WKWebViewConfiguration alloc] init];
    wvConfig.websiteDataStore = [WKWebsiteDataStore defaultDataStore];
    if (@available(macOS 11.0, *)) {
        wvConfig.defaultWebpagePreferences.allowsContentJavaScript = self.enableJs;
    } else {
        #pragma clang diagnostic push
        #pragma clang diagnostic ignored "-Wdeprecated-declarations"
        wvConfig.preferences.javaScriptEnabled = self.enableJs;
        #pragma clang diagnostic pop
    }

    WKUserContentController *ucc = [[WKUserContentController alloc] init];
    [ucc addScriptMessageHandler:self name:@"listenTimeBridge"];
    NSString *bridgeScriptSource =
        @"(function(){"
        @"  function isImportUrl(u){"
        @"    if(!u) return false;"
        @"    var s = String(u).trim();"
        @"    var l = s.toLowerCase();"
        @"    if(l.indexOf('legado://')===0 || l.indexOf('yuedu://')===0) return true;"
        @"    return false;"
        @"  }"
        @"  var origOpen = window.open;"
        @"  window.open = function(u){"
        @"    if(isImportUrl(u)){"
        @"      try{ window.webkit.messageHandlers.listenTimeBridge.postMessage({type:'import', url:String(u)}); }catch(e){}"
        @"      return null;"
        @"    }"
        @"    if(u){ location.href = u; return null; }"
        @"    return origOpen ? origOpen.apply(this, arguments) : null;"
        @"  };"
        @"  document.addEventListener('click', function(ev){"
        @"    var a = ev.target && ev.target.closest ? ev.target.closest('a[href]') : null;"
        @"    if(!a) return;"
        @"    var href = a.getAttribute('href') || '';"
        @"    if(isImportUrl(href)){"
        @"      ev.preventDefault();"
        @"      try{ window.webkit.messageHandlers.listenTimeBridge.postMessage({type:'import', url:href}); }catch(e){}"
        @"    }"
        @"  }, true);"
        @"})();";
    WKUserScript *bridgeScript = [[WKUserScript alloc] initWithSource:bridgeScriptSource injectionTime:WKUserScriptInjectionTimeAtDocumentStart forMainFrameOnly:NO];
    [ucc addUserScript:bridgeScript];
    wvConfig.userContentController = ucc;

    self.webView = [[WKWebView alloc] initWithFrame:NSZeroRect configuration:wvConfig];
    self.webView.navigationDelegate = self;
    self.webView.UIDelegate = self;
    self.webView.allowsBackForwardNavigationGestures = YES;
    self.webView.translatesAutoresizingMaskIntoConstraints = NO;
    NSString *ua = [self.config[@"userAgent"] isKindOfClass:[NSString class]] ? self.config[@"userAgent"] : nil;
    if (ua.length > 0) {
        self.webView.customUserAgent = ua;
    }
    [root addSubview:self.webView];

    // Keep thin progress bar above WKWebView top edge
    [root addSubview:self.progressTrack];

    // Floating glass toast pill
    self.toastContainer = [[NSVisualEffectView alloc] initWithFrame:NSZeroRect];
    self.toastContainer.material = NSVisualEffectMaterialPopover;
    self.toastContainer.blendingMode = NSVisualEffectBlendingModeWithinWindow;
    self.toastContainer.state = NSVisualEffectStateActive;
    self.toastContainer.wantsLayer = YES;
    self.toastContainer.layer.cornerRadius = 18.0;
    self.toastContainer.layer.masksToBounds = YES;
    self.toastContainer.layer.borderWidth = 0.5;
    self.toastContainer.layer.borderColor = [[NSColor separatorColor] colorWithAlphaComponent:0.45].CGColor;
    self.toastContainer.alphaValue = 0.0;
    self.toastContainer.hidden = YES;
    self.toastContainer.translatesAutoresizingMaskIntoConstraints = NO;
    [root addSubview:self.toastContainer];

    self.toastLabel = [NSTextField labelWithString:@""];
    self.toastLabel.font = [NSFont systemFontOfSize:12.5 weight:NSFontWeightMedium];
    self.toastLabel.alignment = NSTextAlignmentCenter;
    self.toastLabel.lineBreakMode = NSLineBreakByTruncatingTail;
    self.toastLabel.translatesAutoresizingMaskIntoConstraints = NO;
    [self.toastContainer addSubview:self.toastLabel];

    [NSLayoutConstraint activateConstraints:@[
        [header.topAnchor constraintEqualToAnchor:root.topAnchor],
        [header.leadingAnchor constraintEqualToAnchor:root.leadingAnchor],
        [header.trailingAnchor constraintEqualToAnchor:root.trailingAnchor],
        [header.heightAnchor constraintEqualToConstant:46],

        [bar.leadingAnchor constraintEqualToAnchor:header.leadingAnchor constant:12],
        [bar.trailingAnchor constraintEqualToAnchor:header.trailingAnchor constant:-12],
        [bar.centerYAnchor constraintEqualToAnchor:header.centerYAnchor],

        [divider.topAnchor constraintEqualToAnchor:header.bottomAnchor],
        [divider.leadingAnchor constraintEqualToAnchor:root.leadingAnchor],
        [divider.trailingAnchor constraintEqualToAnchor:root.trailingAnchor],
        [divider.heightAnchor constraintEqualToConstant:1],

        [self.progressTrack.topAnchor constraintEqualToAnchor:divider.bottomAnchor],
        [self.progressTrack.leadingAnchor constraintEqualToAnchor:root.leadingAnchor],
        [self.progressTrack.trailingAnchor constraintEqualToAnchor:root.trailingAnchor],
        [self.progressTrack.heightAnchor constraintEqualToConstant:2.5],

        [self.progressFill.topAnchor constraintEqualToAnchor:self.progressTrack.topAnchor],
        [self.progressFill.bottomAnchor constraintEqualToAnchor:self.progressTrack.bottomAnchor],
        [self.progressFill.leadingAnchor constraintEqualToAnchor:self.progressTrack.leadingAnchor],
        self.progressWidthConstraint,

        [self.webView.topAnchor constraintEqualToAnchor:divider.bottomAnchor],
        [self.webView.leadingAnchor constraintEqualToAnchor:root.leadingAnchor],
        [self.webView.trailingAnchor constraintEqualToAnchor:root.trailingAnchor],
        [self.webView.bottomAnchor constraintEqualToAnchor:root.bottomAnchor],

        [self.toastContainer.centerXAnchor constraintEqualToAnchor:root.centerXAnchor],
        [self.toastContainer.bottomAnchor constraintEqualToAnchor:root.bottomAnchor constant:-24],
        [self.toastContainer.heightAnchor constraintEqualToConstant:36],
        [self.toastContainer.widthAnchor constraintLessThanOrEqualToAnchor:root.widthAnchor constant:-48],

        [self.toastLabel.leadingAnchor constraintEqualToAnchor:self.toastContainer.leadingAnchor constant:16],
        [self.toastLabel.trailingAnchor constraintEqualToAnchor:self.toastContainer.trailingAnchor constant:-16],
        [self.toastLabel.centerYAnchor constraintEqualToAnchor:self.toastContainer.centerYAnchor]
    ]];

    [self.webView addObserver:self forKeyPath:@"estimatedProgress" options:NSKeyValueObservingOptionNew context:nil];
    [self.webView addObserver:self forKeyPath:@"title" options:NSKeyValueObservingOptionNew context:nil];
    [self.webView addObserver:self forKeyPath:@"URL" options:NSKeyValueObservingOptionNew context:nil];

    [self loadInitialContent];
    [self startStdinReader];

    [NSApp activateIgnoringOtherApps:YES];
    [self.window makeKeyAndOrderFront:nil];
    [self updateNavState];
    EmitJsonEvent(@{@"type": @"ready"});
}

- (void)loadInitialContent {
    if (self.initialHtml && self.initialHtml.length > 0) {
        NSURL *base = (self.baseUrl.length > 0) ? [NSURL URLWithString:self.baseUrl] : nil;
        [self.webView loadHTMLString:self.initialHtml baseURL:base];
        return;
    }
    NSURL *target = [NSURL URLWithString:self.initialUrl ?: @""];
    if (!target || !IsHttpScheme(target.scheme)) {
        [self showToast:[self labelForKey:@"loadFailed" fallback:@"Failed to load page"] isError:YES sticky:YES];
        return;
    }
    NSMutableURLRequest *req = [NSMutableURLRequest requestWithURL:target];
    NSDictionary *headers = [self.config[@"headers"] isKindOfClass:[NSDictionary class]] ? self.config[@"headers"] : nil;
    if (headers) {
        for (id key in headers) {
            id val = headers[key];
            if ([key isKindOfClass:[NSString class]] && [val isKindOfClass:[NSString class]]) {
                [req setValue:(NSString *)val forHTTPHeaderField:(NSString *)key];
            }
        }
    }
    [self.webView loadRequest:req];
}

- (void)startStdinReader {
    dispatch_async(dispatch_get_global_queue(QOS_CLASS_UTILITY, 0), ^{
        char buffer[8192];
        NSMutableData *pending = [NSMutableData data];
        while (YES) {
            ssize_t n = read(STDIN_FILENO, buffer, sizeof(buffer));
            if (n <= 0) {
                dispatch_async(dispatch_get_main_queue(), ^{
                    [NSApp terminate:nil];
                });
                break;
            }
            [pending appendBytes:buffer length:(NSUInteger)n];
            while (YES) {
                NSRange nl = [pending rangeOfData:[@"\n" dataUsingEncoding:NSUTF8StringEncoding] options:0 range:NSMakeRange(0, pending.length)];
                if (nl.location == NSNotFound) break;
                NSData *lineData = [pending subdataWithRange:NSMakeRange(0, nl.location)];
                [pending replaceBytesInRange:NSMakeRange(0, nl.location + 1) withBytes:NULL length:0];
                if (lineData.length == 0) continue;
                NSDictionary *cmd = [NSJSONSerialization JSONObjectWithData:lineData options:0 error:nil];
                if (![cmd isKindOfClass:[NSDictionary class]]) continue;
                dispatch_async(dispatch_get_main_queue(), ^{
                    [self handleHostCommand:cmd];
                });
            }
        }
    });
}

- (void)handleHostCommand:(NSDictionary *)cmd {
    NSString *type = [cmd[@"type"] isKindOfClass:[NSString class]] ? cmd[@"type"] : @"";
    if ([type isEqualToString:@"toast"]) {
        NSString *msg = [cmd[@"message"] isKindOfClass:[NSString class]] ? cmd[@"message"] : @"";
        BOOL isError = [cmd[@"isError"] isKindOfClass:[NSNumber class]] ? [cmd[@"isError"] boolValue] : NO;
        BOOL sticky = [cmd[@"sticky"] isKindOfClass:[NSNumber class]] ? [cmd[@"sticky"] boolValue] : NO;
        [self showToast:msg isError:isError sticky:sticky];
    } else if ([type isEqualToString:@"favorite"]) {
        if ([cmd[@"value"] isKindOfClass:[NSNumber class]]) {
            self.favorite = [cmd[@"value"] boolValue];
            [self updateFavoriteButtonAppearance];
        }
    } else if ([type isEqualToString:@"close"]) {
        [self.window close];
    }
}

- (void)observeValueForKeyPath:(NSString *)keyPath ofObject:(id)object change:(NSDictionary<NSKeyValueChangeKey,id> *)change context:(void *)context {
    if (object != self.webView) return;
    if ([keyPath isEqualToString:@"estimatedProgress"]) {
        double progress = self.webView.estimatedProgress;
        CGFloat fullWidth = self.progressTrack.bounds.size.width;
        if (progress >= 0.999 || !self.isLoading) {
            self.progressWidthConstraint.constant = fullWidth;
            dispatch_after(dispatch_time(DISPATCH_TIME_NOW, (int64_t)(0.18 * NSEC_PER_SEC)), dispatch_get_main_queue(), ^{
                if (!self.isLoading) {
                    self.progressTrack.hidden = YES;
                    self.progressWidthConstraint.constant = 0;
                }
            });
        } else {
            self.progressTrack.hidden = NO;
            self.progressWidthConstraint.constant = MAX(18.0, fullWidth * (CGFloat)progress);
        }
    } else {
        [self updateNavState];
    }
}

- (void)backAction:(id)sender {
    if (self.webView.canGoBack) [self.webView goBack];
}

- (void)forwardAction:(id)sender {
    if (self.webView.canGoForward) [self.webView goForward];
}

- (void)reloadAction:(id)sender {
    if (self.webView.URL && IsHttpScheme(self.webView.URL.scheme)) {
        [self.webView reload];
    } else {
        [self loadInitialContent];
    }
}

- (void)favoriteAction:(id)sender {
    EmitJsonEvent(@{@"type": @"favorite"});
}

- (void)openBrowserAction:(id)sender {
    NSURL *u = (self.webView.URL && IsHttpScheme(self.webView.URL.scheme))
        ? self.webView.URL
        : [NSURL URLWithString:self.initialUrl ?: @""];
    if (u && IsHttpScheme(u.scheme)) {
        EmitJsonEvent(@{@"type": @"openBrowser", @"url": u.absoluteString});
    }
}

- (void)closeWindowAction:(id)sender {
    [self.window close];
}

#pragma mark - WKScriptMessageHandler

- (void)userContentController:(WKUserContentController *)userContentController didReceiveScriptMessage:(WKScriptMessage *)message {
    if (![message.body isKindOfClass:[NSDictionary class]]) return;
    NSDictionary *dict = (NSDictionary *)message.body;
    NSString *type = [dict[@"type"] isKindOfClass:[NSString class]] ? dict[@"type"] : @"";
    NSString *url = [dict[@"url"] isKindOfClass:[NSString class]] ? dict[@"url"] : @"";
    if ([type isEqualToString:@"import"] && url.length > 0) {
        EmitJsonEvent(@{@"type": @"import", @"url": url});
    }
}

#pragma mark - WKNavigationDelegate

- (void)webView:(WKWebView *)webView decidePolicyForNavigationAction:(WKNavigationAction *)navigationAction decisionHandler:(void (^)(WKNavigationActionPolicy))decisionHandler {
    NSURL *url = navigationAction.request.URL;
    NSString *scheme = url.scheme;
    if (IsSourceScheme(scheme)) {
        EmitJsonEvent(@{@"type": @"import", @"url": url.absoluteString ?: @""});
        decisionHandler(WKNavigationActionPolicyCancel);
        return;
    }
    if (navigationAction.targetFrame.isMainFrame &&
        navigationAction.navigationType == WKNavigationTypeLinkActivated &&
        IsJsonUrl(url)) {
        EmitJsonEvent(@{@"type": @"import", @"url": url.absoluteString ?: @""});
        decisionHandler(WKNavigationActionPolicyCancel);
        return;
    }
    NSString *lower = [scheme lowercaseString];
    BOOL allowed = IsHttpScheme(lower) || [lower isEqualToString:@"about"] || [lower isEqualToString:@"data"] || [lower isEqualToString:@"blob"];
    decisionHandler(allowed ? WKNavigationActionPolicyAllow : WKNavigationActionPolicyCancel);
}

- (void)webView:(WKWebView *)webView decidePolicyForNavigationResponse:(WKNavigationResponse *)navigationResponse decisionHandler:(void (^)(WKNavigationResponsePolicy))decisionHandler {
    NSURL *url = navigationResponse.response.URL;
    NSString *mime = [[navigationResponse.response MIMEType] lowercaseString];
    BOOL isJsonMime = (mime && [mime containsString:@"json"]);
    BOOL isAttachment = NO;
    if ([navigationResponse.response isKindOfClass:[NSHTTPURLResponse class]]) {
        NSDictionary *hdrs = [(NSHTTPURLResponse *)navigationResponse.response allHeaderFields];
        for (NSString *k in hdrs) {
            if ([[k lowercaseString] isEqualToString:@"content-disposition"]) {
                NSString *v = [[hdrs[k] description] lowercaseString];
                if ([v containsString:@"attachment"] || [v containsString:@".json"]) {
                    isAttachment = YES;
                }
            }
        }
    }
    if (navigationResponse.isForMainFrame && IsHttpScheme(url.scheme) &&
        ((isJsonMime && (!navigationResponse.canShowMIMEType || isAttachment || IsJsonUrl(url))) ||
         (isAttachment && IsJsonUrl(url)))) {
        EmitJsonEvent(@{@"type": @"import", @"url": url.absoluteString ?: @""});
        decisionHandler(WKNavigationResponsePolicyCancel);
        return;
    }
    decisionHandler(WKNavigationResponsePolicyAllow);
}

- (void)webView:(WKWebView *)webView didStartProvisionalNavigation:(WKNavigation *)navigation {
    self.isLoading = YES;
    self.progressTrack.hidden = NO;
    [self updateNavState];
}

- (void)webView:(WKWebView *)webView didFinishNavigation:(WKNavigation *)navigation {
    self.isLoading = NO;
    [self updateNavState];
    if (!self.recordedRead) {
        self.recordedRead = YES;
        EmitJsonEvent(@{@"type": @"read"});
    }
    if (self.enableJs && self.initialHtml.length == 0 && self.injectJs.length > 0) {
        [webView evaluateJavaScript:self.injectJs completionHandler:nil];
    }
}

- (void)webView:(WKWebView *)webView didFailProvisionalNavigation:(WKNavigation *)navigation withError:(NSError *)error {
    self.isLoading = NO;
    [self updateNavState];
    if (error.code == NSURLErrorCancelled || error.code == 102) return;
    [self showToast:[self labelForKey:@"loadFailed" fallback:@"Failed to load page"] isError:YES sticky:NO];
}

- (void)webView:(WKWebView *)webView didFailNavigation:(WKNavigation *)navigation withError:(NSError *)error {
    self.isLoading = NO;
    [self updateNavState];
    if (error.code == NSURLErrorCancelled || error.code == 102) return;
    [self showToast:[self labelForKey:@"loadFailed" fallback:@"Failed to load page"] isError:YES sticky:NO];
}

#pragma mark - WKUIDelegate

- (WKWebView *)webView:(WKWebView *)webView createWebViewWithConfiguration:(WKWebViewConfiguration *)configuration forNavigationAction:(WKNavigationAction *)navigationAction windowFeatures:(WKWindowFeatures *)windowFeatures {
    NSURL *url = navigationAction.request.URL;
    if (IsSourceScheme(url.scheme)) {
        EmitJsonEvent(@{@"type": @"import", @"url": url.absoluteString ?: @""});
        return nil;
    }
    if (IsJsonUrl(url)) {
        EmitJsonEvent(@{@"type": @"import", @"url": url.absoluteString ?: @""});
        return nil;
    }
    if (url && IsHttpScheme(url.scheme)) {
        [webView loadRequest:navigationAction.request];
    }
    return nil;
}

- (void)webView:(WKWebView *)webView runJavaScriptAlertPanelWithMessage:(NSString *)message initiatedByFrame:(WKFrameInfo *)frame completionHandler:(void (^)(void))completionHandler {
    NSAlert *alert = [[NSAlert alloc] init];
    alert.messageText = message ?: @"";
    [alert beginSheetModalForWindow:self.window completionHandler:^(NSModalResponse returnCode) {
        completionHandler();
    }];
}

- (void)webView:(WKWebView *)webView runJavaScriptConfirmPanelWithMessage:(NSString *)message initiatedByFrame:(WKFrameInfo *)frame completionHandler:(void (^)(BOOL))completionHandler {
    NSAlert *alert = [[NSAlert alloc] init];
    alert.messageText = message ?: @"";
    [alert addButtonWithTitle:[self labelForKey:@"confirm" fallback:@"OK"]];
    [alert addButtonWithTitle:[self labelForKey:@"cancel" fallback:@"Cancel"]];
    [alert beginSheetModalForWindow:self.window completionHandler:^(NSModalResponse returnCode) {
        completionHandler(returnCode == NSAlertFirstButtonReturn);
    }];
}

- (void)webView:(WKWebView *)webView runJavaScriptTextInputPanelWithPrompt:(NSString *)prompt defaultText:(NSString *)defaultText initiatedByFrame:(WKFrameInfo *)frame completionHandler:(void (^)(NSString * _Nullable))completionHandler {
    NSAlert *alert = [[NSAlert alloc] init];
    alert.messageText = prompt ?: @"";
    [alert addButtonWithTitle:[self labelForKey:@"confirm" fallback:@"OK"]];
    [alert addButtonWithTitle:[self labelForKey:@"cancel" fallback:@"Cancel"]];
    NSTextField *input = [[NSTextField alloc] initWithFrame:NSMakeRect(0, 0, 260, 24)];
    input.stringValue = defaultText ?: @"";
    alert.accessoryView = input;
    [alert beginSheetModalForWindow:self.window completionHandler:^(NSModalResponse returnCode) {
        completionHandler(returnCode == NSAlertFirstButtonReturn ? input.stringValue : nil);
    }];
}

#pragma mark - NSWindowDelegate

- (void)windowWillClose:(NSNotification *)notification {
    @try {
        [self.webView removeObserver:self forKeyPath:@"estimatedProgress"];
        [self.webView removeObserver:self forKeyPath:@"title"];
        [self.webView removeObserver:self forKeyPath:@"URL"];
    } @catch (NSException *ignored) {}
    EmitJsonEvent(@{@"type": @"closed"});
    [NSApp terminate:nil];
}

@end

int main(int argc, const char * argv[]) {
    @autoreleasepool {
        if (argc < 2) {
            fprintf(stderr, "Usage: listentime-rss-webview <config.json>\n");
            return 2;
        }
        NSString *configPath = [NSString stringWithUTF8String:argv[1]];
        NSData *data = [NSData dataWithContentsOfFile:configPath];
        [[NSFileManager defaultManager] removeItemAtPath:configPath error:nil];
        if (!data) {
            fprintf(stderr, "Unable to read config file\n");
            return 3;
        }
        NSError *err = nil;
        id obj = [NSJSONSerialization JSONObjectWithData:data options:0 error:&err];
        if (![obj isKindOfClass:[NSDictionary class]] || err) {
            fprintf(stderr, "Invalid JSON config\n");
            return 4;
        }
        NSApplication *app = [NSApplication sharedApplication];
        [app setActivationPolicy:NSApplicationActivationPolicyAccessory];
        RssWebViewController *controller = [[RssWebViewController alloc] initWithConfig:(NSDictionary *)obj];
        app.delegate = controller;
        [app run];
    }
    return 0;
}
