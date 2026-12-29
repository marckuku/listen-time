package io.github.marckuku.listentime.core.protocol

/**
 * Public expression names used by the official Ximalaya sound-page and album-review comment renderer.
 * Assets stay on the official CDN; unmatched tokens remain readable text.
 */
object XmlyCommentEmojis {
    const val BaseUrl = "https://s1.xmcdn.com/css/img/face/"

    val Entries: Map<String, String> = mapOf(
        "呵呵" to "d_hehe.gif", // ui-text: data
        "嘻嘻" to "d_xixi.gif", // ui-text: data
        "哈哈" to "d_haha.gif", // ui-text: data
        "太开心" to "d_taikaixin.gif", // ui-text: data
        "亲亲" to "d_qinqin.gif", // ui-text: data
        "酷" to "d_ku.gif", // ui-text: data
        "拜拜" to "d_baibai.gif", // ui-text: data
        "可爱" to "d_keai.gif", // ui-text: data
        "馋嘴" to "d_chanzui.gif", // ui-text: data
        "花心" to "d_huaxin.gif", // ui-text: data
        "爱你" to "d_aini.gif", // ui-text: data
        "汗" to "d_han.gif", // ui-text: data
        "鄙视" to "d_bishi.gif", // ui-text: data
        "怒" to "d_nu.gif", // ui-text: data
        "失望" to "d_shiwang.gif", // ui-text: data
        "害羞" to "d_haixiu.gif", // ui-text: data
        "可怜" to "d_kelian.gif", // ui-text: data
        "悲伤" to "d_beishang.gif", // ui-text: data
        "泪" to "d_lei.gif", // ui-text: data
        "闭嘴" to "d_bizui.gif", // ui-text: data
        "委屈" to "d_weiqu.gif", // ui-text: data
        "挖鼻屎" to "d_wabishi.gif", // ui-text: data
        "思考" to "d_sikao.gif", // ui-text: data
        "疑问" to "d_yiwen.gif", // ui-text: data
        "嘘" to "d_xu.gif", // ui-text: data
        "晕" to "d_yun.gif", // ui-text: data
        "书呆子" to "d_shudaizi.gif", // ui-text: data
        "阴险" to "d_yinxian.gif", // ui-text: data
        "做鬼脸" to "d_zuoguilian.gif", // ui-text: data
        "黑线" to "d_heixian.gif", // ui-text: data
        "吃惊" to "d_chijing.gif", // ui-text: data
        "衰" to "d_shuai.gif", // ui-text: data
        "怒骂" to "d_numa.gif", // ui-text: data
        "愤怒" to "d_fennu.gif", // ui-text: data
        "左哼哼" to "d_zuohengheng.gif", // ui-text: data
        "右哼哼" to "d_youhengheng.gif", // ui-text: data
        "哼" to "d_heng.gif", // ui-text: data
        "懒得理你" to "d_landelini.gif", // ui-text: data
        "打哈气" to "d_dahaqi.gif", // ui-text: data
        "钱" to "d_qian.gif", // ui-text: data
        "偷笑" to "d_touxiao.gif", // ui-text: data
        "鼓掌" to "d_guzhang.gif", // ui-text: data
        "生病" to "d_shengbing.gif", // ui-text: data
        "感冒" to "d_ganmao.gif", // ui-text: data
        "困" to "d_kun.gif", // ui-text: data
        "睡觉" to "d_shuijiao.gif", // ui-text: data
        "抓狂" to "d_zhuakuang.gif", // ui-text: data
        "吐" to "d_tu.gif", // ui-text: data
        "顶" to "d_ding.gif", // ui-text: data
        "男孩儿" to "d_nanhaier.gif", // ui-text: data
        "女孩儿" to "d_nvhaier.gif", // ui-text: data
        "兔子" to "d_tuzi.gif", // ui-text: data
        "熊猫" to "d_xiongmao.gif", // ui-text: data
        "猪头" to "d_zhutou.gif", // ui-text: data
        "奥特曼" to "d_aoteman.gif", // ui-text: data
        "互粉" to "f_hufen.gif", // ui-text: data
        "神马" to "f_shenma.gif", // ui-text: data
        "萌" to "f_meng.gif", // ui-text: data
        "囧" to "f_jiong.gif", // ui-text: data
        "给力" to "f_geili.gif", // ui-text: data
        "心" to "l_xin.gif", // ui-text: data
        "爱心传递" to "l_aixinchuandi.gif", // ui-text: data
        "伤心" to "l_shangxin.gif", // ui-text: data
        "帅" to "f_shuai.gif", // ui-text: data
        "威武" to "f_v5.gif", // ui-text: data
        "喜" to "f_xi.gif", // ui-text: data
        "发红包" to "o_fahongbao.gif", // ui-text: data
        "握手" to "h_woshou.gif", // ui-text: data
        "耶" to "h_ye.gif", // ui-text: data
        "赞" to "h_zan.gif", // ui-text: data
        "ok" to "h_ok.gif",
        "good" to "h_good.gif",
        "弱" to "h_ruo.gif", // ui-text: data
        "最差" to "h_zuicha.gif", // ui-text: data
        "不要" to "h_buyao.gif", // ui-text: data
        "拳头" to "h_quantou.gif", // ui-text: data
        "haha" to "h_haha.gif",
        "太阳" to "w_taiyang.gif", // ui-text: data
        "月亮" to "w_yueliang.gif", // ui-text: data
        "蛋糕" to "o_dangao.gif", // ui-text: data
        "咖啡" to "o_kafei.gif", // ui-text: data
        "干杯" to "o_ganbei.gif", // ui-text: data
        "西瓜" to "o_xigua.gif", // ui-text: data
        "礼物" to "o_liwu.gif", // ui-text: data
        "鲜花" to "w_xianhua.gif", // ui-text: data
        "落叶" to "w_luoye.gif", // ui-text: data
        "绿丝带" to "o_lvsidai.gif", // ui-text: data
        "红丝带" to "o_hongsidai.gif", // ui-text: data
        "围观" to "o_weiguan.gif", // ui-text: data
        "雪人" to "w_xueren.gif", // ui-text: data
        "钟" to "o_zhong.gif", // ui-text: data
        "微风" to "w_weifeng.gif", // ui-text: data
        "下雨" to "w_xiayu.gif", // ui-text: data
        "雪" to "w_xue.gif", // ui-text: data
        "沙尘暴" to "w_shachenbao.gif", // ui-text: data
        "浮云" to "w_fuyun.gif", // ui-text: data
        "足球" to "o_zuqiu.gif", // ui-text: data
        "手套" to "o_shoutao.gif", // ui-text: data
        "围脖" to "o_weibo.gif", // ui-text: data
        "温暖帽子" to "o_wennuanmaozi.gif", // ui-text: data
        "自行车" to "o_zixingche.gif", // ui-text: data
        "汽车" to "o_qiche.gif", // ui-text: data
        "飞机" to "o_feiji.gif", // ui-text: data
        "手机" to "o_shouji.gif", // ui-text: data
        "音乐" to "o_yinyue.gif", // ui-text: data
        "话筒" to "o_huatong.gif", // ui-text: data
        "照相机" to "o_zhaoxiangji.gif", // ui-text: data
        "电影" to "o_dianying.gif", // ui-text: data
        "风扇" to "o_fengshan.gif", // ui-text: data
        "实习" to "o_shixi.gif", // ui-text: data
    )

    fun urlFor(name: String): String? = Entries[name]?.let { BaseUrl + it }
}
