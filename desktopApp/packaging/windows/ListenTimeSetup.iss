; Listen Time Windows Setup Script (Inno Setup 6)
; Produces a standard Windows .exe installer wizard with:
; - Per-user install by default (no UAC admin prompt required) with directory picker
; - Desktop shortcut checkbox checked by default
; - Start Menu shortcut & uninstaller
; - legado:// and yuedu:// URL protocol registration (cleaned up on uninstall)
; - Finish page with "Launch Listen Time" checked by default

#ifndef AppVersion
  #define AppVersion "0.3.5"
#endif

#ifndef SourceDir
  #define SourceDir "..\..\build\compose\binaries\main-release\app\Listen Time"
#endif

#ifndef OutputDir
  #define OutputDir "..\..\build\compose\binaries\main-release\exe"
#endif

#ifndef OutputBaseFilename
  #define OutputBaseFilename "listen-time-windows-x64-setup"
#endif

[Setup]
AppId={{9B7253B4-8242-4D9E-9A55-76C0E34E2E19}
AppName=Listen Time
AppVersion={#AppVersion}
AppPublisher=Listen Time
DefaultDirName={autopf}\Listen Time
DefaultGroupName=Listen Time
AllowNoIcons=yes
DisableDirPage=no
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
PrivilegesRequiredOverridesAllowed=dialog
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
WizardStyle=modern
WizardResizable=yes
Compression=lzma2
SolidCompression=no
OutputDir={#OutputDir}
OutputBaseFilename={#OutputBaseFilename}
SetupIconFile=..\icons\app-icon.ico
UninstallDisplayIcon={app}\Listen Time.exe
CloseApplications=yes
RestartApplications=no

[Languages]
#ifdef ChineseIslPath
Name: "chinesesimplified"; MessagesFile: "{#ChineseIslPath}"
#endif
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"

[Files]
Source: "{#SourceDir}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\Listen Time\Listen Time"; Filename: "{app}\Listen Time.exe"
Name: "{autodesktop}\Listen Time"; Filename: "{app}\Listen Time.exe"; Tasks: desktopicon

[Registry]
Root: HKA; Subkey: "Software\Classes\legado"; ValueType: string; ValueName: ""; ValueData: "URL:Listen Time Source Import"; Flags: uninsdeletekey
Root: HKA; Subkey: "Software\Classes\legado"; ValueType: string; ValueName: "URL Protocol"; ValueData: ""
Root: HKA; Subkey: "Software\Classes\legado\DefaultIcon"; ValueType: string; ValueName: ""; ValueData: """{app}\Listen Time.exe"",0"
Root: HKA; Subkey: "Software\Classes\legado\shell\open\command"; ValueType: string; ValueName: ""; ValueData: """{app}\Listen Time.exe"" ""%1"""

Root: HKA; Subkey: "Software\Classes\yuedu"; ValueType: string; ValueName: ""; ValueData: "URL:Listen Time Source Import"; Flags: uninsdeletekey
Root: HKA; Subkey: "Software\Classes\yuedu"; ValueType: string; ValueName: "URL Protocol"; ValueData: ""
Root: HKA; Subkey: "Software\Classes\yuedu\DefaultIcon"; ValueType: string; ValueName: ""; ValueData: """{app}\Listen Time.exe"",0"
Root: HKA; Subkey: "Software\Classes\yuedu\shell\open\command"; ValueType: string; ValueName: ""; ValueData: """{app}\Listen Time.exe"" ""%1"""

[Run]
Filename: "{app}\Listen Time.exe"; Description: "{cm:LaunchProgram,Listen Time}"; Flags: nowait postinstall skipifsilent
