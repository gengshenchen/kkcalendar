package com.karl.kkcalendar.domain.almanac

import androidx.compose.runtime.Immutable
import com.karl.kkcalendar.domain.model.AlmanacDetailModel

@Immutable
data class AlmanacTermExplanation(
    val title: String,
    val plainLabel: String?,
    val category: String,
    val summary: String,
    val detail: String,
    val tip: String? = null
)

@Immutable
data class AlmanacPlainSummary(
    val headline: String,
    val moodBadge: String,
    val isPositive: Boolean,
    val points: List<String>
)

@Immutable
data class ReadingGuideStep(
    val step: Int,
    val title: String,
    val description: String
)

private data class TabooEntry(
    val plainLabel: String,
    val category: String,
    val meaning: String,
    val tip: String? = null
)

private data class DutyEntry(
    val shortMood: String,
    val isFavorable: Boolean,
    val summary: String,
    val detail: String
)

private data class TwelveStarEntry(
    val summary: String,
    val detail: String
)

private data class MansionEntry(
    val fullName: String,
    val detail: String
)

object AlmanacExplainer {

    private val tabooDict: Map<String, TabooEntry> = mapOf(
        // 祭祀与祈福
        "祭祀" to TabooEntry("祭祖祭祀", "祭祀祈福", "指祭拜祖先、神明或扫墓追思等传统仪式。"),
        "祈福" to TabooEntry("祈福许愿", "祭祀祈福", "指祈求平安、健康、顺利等心愿活动，如去寺庙许愿或举办简单的祈愿仪式。"),
        "求嗣" to TabooEntry("备孕求子", "祭祀祈福", "传统指祈求子嗣或生育后代，现代多理解为备孕相关安排。"),
        "开光" to TabooEntry("佛像开光", "祭祀祈福", "新请回的神像、佛像或吉祥物经仪式正式安奉启用的过程。"),
        "塑绘" to TabooEntry("雕塑彩绘", "祭祀祈福", "塑建或彩绘神像、佛像，以及寺庙内的壁画和装饰绘制。"),
        "齐醮" to TabooEntry("道场法事", "祭祀祈福", "道教设坛祭祷、祈平安或超度的法事活动（常见写法也作「斋醮」）。"),
        "斋醮" to TabooEntry("道场法事", "祭祀祈福", "传统设坛祈福、消灾或追思的超度仪式。"),
        "沐浴" to TabooEntry("净身理容", "祭祀祈福", "指祈福前的斋戒净身或正式洗浴更衣，一般日常洗澡不受黄历限制。"),
        "酬神" to TabooEntry("还愿谢神", "祭祀祈福", "愿望实现后感谢神明庇佑的还愿仪式。"),
        "造庙" to TabooEntry("建庙修祠", "祭祀祈福", "建造或修缮寺庙、祠堂等祭祀场所。"),
        "祀灶" to TabooEntry("祭拜灶神", "祭祀祈福", "传统腊月小年或乔迁时祭拜灶神的习俗。"),
        "焚香" to TabooEntry("上香祭拜", "祭祀祈福", "在家中神位或寺庙点燃香烛表达敬意与祈愿。"),
        "谢土" to TabooEntry("完工谢土", "祭祀祈福", "建房、装修或动土工程全部完工后，祭谢土地神的收尾仪式。"),
        "出火" to TabooEntry(
            "移神搬香炉",
            "搬家装修",
            "搬家前将神明牌位、香炉等迁移出原屋的仪式，现代家庭若无供奉通常可忽略。",
            tip = "常被误解为出门点火做饭。其实它特指迁移神位香炉，普通搬家没供奉的话看「入宅」「移徙」就行。"
        ),
        "雕刻" to TabooEntry("雕刻工艺", "手艺农事", "指雕刻石碑、木雕、印章等需要动刀琢磨的精细工艺。"),

        // 婚恋与家庭
        "嫁娶" to TabooEntry(
            "结婚",
            "婚恋家庭",
            "传统指男方迎娶、女方出嫁，就是举办婚礼或领证成婚。",
            tip = "如果只是订婚或提亲，优先看「订盟」「纳采」；正式办婚礼或领证主要看「嫁娶」。"
        ),
        "订婚" to TabooEntry("订婚", "婚恋家庭", "双方约定婚姻关系、举行订婚仪式或互换信物。"),
        "纳采" to TabooEntry(
            "提亲送彩礼",
            "婚恋家庭",
            "传统「六礼」之一，指男方请媒人或亲自上门提亲、送礼定亲意。",
            tip = "和「订盟」接近，但「纳采」偏重上门提亲与商定彩礼，正式交换订婚信物多看「订盟」。"
        ),
        "问名" to TabooEntry("商议婚期", "婚恋家庭", "传统婚姻礼节，指双方家长见面互相了解家庭情况、核对生辰八字。"),
        "纳婿" to TabooEntry("入赘招婿", "婚恋家庭", "传统指女方家庭招婿上门成婚。"),
        "归宁" to TabooEntry("婚后回门", "婚恋家庭", "新婚夫妇在婚礼后一起回娘家省亲拜望父母。"),
        "安床" to TabooEntry(
            "安装新床",
            "搬家装修",
            "新婚安置婚床、搬家摆床或更换主卧大床并正式定位。",
            tip = "通常指正式放好新床或婚床。如果是挪动旧床大扫除，不必太紧张。"
        ),
        "合帐" to TabooEntry("布置婚床", "婚恋家庭", "传统指挂蚊帐、铺设新房床品等整理婚房的工序。"),
        "冠笄" to TabooEntry("成人礼", "婚恋家庭", "古代男女成年的礼仪（男行冠礼，女行笄礼），现代对应成人仪式。"),
        "订盟" to TabooEntry(
            "正式订婚",
            "婚恋家庭",
            "双方订下婚约、交换信物或举办订婚宴（俗称「小定」「文定」）。",
            tip = "和「纳采」相比，「订盟」更接近现代意义的正式订婚；办婚礼则看「嫁娶」。"
        ),
        "进人口" to TabooEntry(
            "领养添丁",
            "婚恋家庭",
            "古代指领养子女、收徒入籍或买进奴仆，现代多指领养宠物或家庭正式添新成员。",
            tip = "现代不少黄历把它延伸为领养猫狗等宠物回家的日子，和「入宅」（人搬新家）不同。"
        ),
        "裁衣" to TabooEntry("做新衣", "日常起居", "传统指裁剪布料制作新衣，现代多指量体定制西装、礼服或婚纱。"),
        "挽面" to TabooEntry("修面美容", "日常起居", "传统用丝线绞去面部细毛、修容整理的习俗，多见于婚嫁前准备。"),
        "开容" to TabooEntry("新娘开脸", "婚恋家庭", "旧时女子出嫁前修眉、理面、整理仪容的仪式。"),

        // 丧葬与先人
        "修坟" to TabooEntry("修缮祖坟", "丧葬祭祀", "修补、整修已有的坟墓或墓地周边设施。"),
        "启钻" to TabooEntry(
            "迁坟起骨",
            "丧葬祭祀",
            "指打开旧墓穴迁葬或捡骨重葬（又写「启攒」），与平时扫墓完全不同。",
            tip = "不要和普通扫墓混淆，普通祭扫看「祭祀」即可。"
        ),
        "破土" to TabooEntry(
            "丧葬挖土",
            "丧葬祭祀",
            "仅指丧葬时挖墓穴、动阴宅的土，属于白事术语。",
            tip = "最容易看错的词！家里装修、盖房、拆墙要看「动土」「修造」，「破土」专指下葬挖墓。"
        ),
        "安葬" to TabooEntry("下葬入土", "丧葬祭祀", "举行遗体或骨灰安葬入墓的仪式。"),
        "立碑" to TabooEntry("竖立墓碑", "丧葬祭祀", "在墓地正式竖立或更换墓碑。"),
        "成服" to TabooEntry("穿戴孝服", "丧葬祭祀", "传统丧礼中亲属正式穿上孝服哀悼的仪式。"),
        "除服" to TabooEntry("脱去孝服", "丧葬祭祀", "守孝期满后正式脱下孝服、恢复日常穿着的仪式。"),
        "开生坟" to TabooEntry("预建寿墓", "丧葬祭祀", "长辈健在时提前修筑的墓穴。"),
        "合寿木" to TabooEntry("定制棺木", "丧葬祭祀", "古代指提前制作或合上棺材的木工工序。"),
        "入殓" to TabooEntry("遗体入棺", "丧葬祭祀", "将逝者遗体整理安放进棺木内的仪式。"),
        "移柩" to TabooEntry("出殡移棺", "丧葬祭祀", "举行丧礼时移动灵柩前往安葬地点。"),
        "普渡" to TabooEntry("普渡超度", "丧葬祭祀", "中元节或法事中祭拜孤魂、超度亡灵的民俗活动。"),
        "行丧" to TabooEntry("治丧出殡", "丧葬祭祀", "办理丧事、举行吊唁或出殡仪式。"),

        // 搬家与建筑装修
        "入宅" to TabooEntry(
            "搬入新家",
            "搬家装修",
            "正式搬进从未住过的新房或新购住宅开始生活。",
            tip = "常和「移徙」混淆：新房首住看「入宅」；搬进二手房、租房或从旧屋搬往另一处旧屋看「移徙」。"
        ),
        "安香" to TabooEntry("安放香炉", "搬家装修", "搬家或装修后，将祖先牌位、神位香炉重新安放并上香。"),
        "安门" to TabooEntry("安装大门", "搬家装修", "房屋安装或更换入户门、防盗门、庭院大门等。"),
        "修造" to TabooEntry(
            "房屋装修",
            "搬家装修",
            "对已有房屋进行翻新、修缮、改造、刷墙铺砖等施工。",
            tip = "新盖房子开工看「动土」「起基」，老房翻新或室内装修优先看「修造」。"
        ),
        "起基" to TabooEntry(
            "开挖地基",
            "搬家装修",
            "建造房屋前确定地基边界并开始挖槽打基础。",
            tip = "室内简单装修一般不用看「起基」，自建房或大工程开工才需要留意。"
        ),
        "动土" to TabooEntry(
            "装修动工",
            "搬家装修",
            "阳宅（居住或商用建筑）首次动工、打墙、开挖地基或装修敲锤开工。",
            tip = "别和「破土」搞混：盖房、装修开工看「动土」；挖墓下葬才叫「破土」。"
        ),
        "上梁" to TabooEntry("架设主梁", "搬家装修", "传统建房时将屋顶正中主梁架上屋顶的重要节点仪式。"),
        "竖柱" to TabooEntry("立柱开工", "搬家装修", "传统建房时立起承重木柱或现代浇筑主要立柱的工序。"),
        "开井开池" to TabooEntry("挖井凿池", "搬家装修", "新挖水井、蓄水池、鱼塘或庭院水景。"),
        "作陂放水" to TabooEntry("筑堤放水", "农事水利", "修筑蓄水坡坝并引水灌溉或排涝的农田水利作业。"),
        "拆卸" to TabooEntry("拆除旧物", "搬家装修", "拆除旧墙、旧家具、吊顶、违建或老屋结构。"),
        "破屋" to TabooEntry("拆毁旧屋", "搬家装修", "拆除不再使用的老旧房屋或附属棚屋。"),
        "坏垣" to TabooEntry("拆除围墙", "搬家装修", "敲掉、拆除旧的围墙或庭院隔断墙。"),
        "补垣" to TabooEntry("修补墙体", "搬家装修", "填补、修缮破损的墙壁、裂缝或院墙。"),
        "伐木做梁" to TabooEntry("砍木做梁", "搬家装修", "砍伐木材用来加工房屋大梁或主要木构件。"),
        "作灶" to TabooEntry("装新灶台", "搬家装修", "新建、更换厨房灶台或安装燃气灶具。"),
        "解除" to TabooEntry(
            "大扫除清污",
            "日常起居",
            "传统指清洗宅舍、驱除晦气霉运，现代常对应彻底大扫除、断舍离或体检后调理身体。",
            tip = "看起来像「解除合同」，但在黄历里主要是「扫除污秽、去晦气」的意思。签或解合同看「立券」「交易」。"
        ),
        "开柱眼" to TabooEntry("打孔开榫", "搬家装修", "传统木构建筑在柱子上凿卯眼，现代可对应墙面打孔、开槽。"),
        "穿屏扇架" to TabooEntry("装隔断门扇", "搬家装修", "安装屏风、隔断框架或推拉门扇的木作工序。"),
        "盖屋合脊" to TabooEntry("封顶铺瓦", "搬家装修", "给新房盖顶铺瓦、封好屋脊的收尾工程。"),
        "开厕" to TabooEntry("修建厕所", "搬家装修", "新建或改造卫生间、厕所位置及下水通道。"),
        "造仓" to TabooEntry("修建仓库", "搬家装修", "建造粮仓、储物间或商用库房。"),
        "塞穴" to TabooEntry("封堵洞穴", "搬家装修", "堵塞鼠洞、虫蚁洞或房屋墙壁的空洞缝隙，防漏防虫。"),
        "平治道涂" to TabooEntry("修路整平", "农事水利", "铺修、整平院落道路、门口路面或乡村土路。"),
        "造桥" to TabooEntry("建桥修路", "农事水利", "建造或修缮桥梁、涵洞及过水通道。"),
        "作厕" to TabooEntry("修建厕所", "搬家装修", "修筑或改动厕所、化粪池及卫浴设施。"),
        "筑堤" to TabooEntry("修筑堤坝", "农事水利", "加固或新建河堤、水库坝体以防洪水。"),
        "开池" to TabooEntry("挖池蓄水", "农事水利", "新挖池塘、景观鱼池或农用蓄水坑。"),
        "伐木" to TabooEntry("砍伐树木", "农事水利", "砍伐木材或清理枯树大树。"),
        "开渠" to TabooEntry("开挖水渠", "农事水利", "挖掘灌溉渠、排水沟或室外管沟。"),
        "掘井" to TabooEntry("打井取水", "农事水利", "钻井、挖水井寻找地下水源。"),
        "扫舍" to TabooEntry("打扫屋舍", "日常起居", "彻底清扫房屋、整理杂物、除旧迎新。"),
        "放水" to TabooEntry("引水排水", "农事水利", "开闸放水灌溉农田，或排放池塘、管道积水。"),
        "造屋" to TabooEntry("新建房屋", "搬家装修", "新建住宅、棚房或商用建筑主体。"),
        "合脊" to TabooEntry("屋顶封脊", "搬家装修", "屋顶铺完瓦片后砌合正脊，标志着主体封顶。"),
        "造畜稠" to TabooEntry("搭畜禽棚", "农事水利", "搭建或修缮养牛、养猪、养鸡等畜禽圈舍。"),
        "修门" to TabooEntry("修理门户", "搬家装修", "检修门锁、调整门扇、修补大门或室内门框。"),
        "定磉" to TabooEntry("安放柱础", "搬家装修", "建房时在柱底安放石磉墩（承重基石）的工序。"),
        "作梁" to TabooEntry("制作大梁", "搬家装修", "打造或安装房屋承重横梁。"),
        "修饰垣墙" to TabooEntry("粉刷外墙", "搬家装修", "粉刷、装修庭院围墙或建筑内外墙面。"),
        "架马" to TabooEntry("搭设支架", "搬家装修", "施工前搭脚手架、马凳或支撑架以便作业。"),
        "起基动土" to TabooEntry(
            "挖地基开工",
            "搬家装修",
            "建房开工并正式开挖地基，是「起基」与「动土」的合称。",
            tip = "专指阳宅施工开工；如果是丧葬挖墓，对应的术语是「破土」。"
        ),
        "破屋坏垣" to TabooEntry("拆屋拆墙", "搬家装修", "同时拆除老旧房屋和围墙结构，多指拆迁或大改造。"),
        "盖屋" to TabooEntry("盖房铺顶", "搬家装修", "建造屋顶、铺瓦或搭盖棚屋顶部。"),
        "造仓库" to TabooEntry("建储物仓", "搬家装修", "建造用于囤粮、存货或堆放物资的仓库。"),

        // 商贸、财物与职场
        "开市" to TabooEntry(
            "开业开张",
            "商贸财物",
            "公司、店铺、工作室正式开业开张，也指年后第一天复工开工。",
            tip = "日常买东西看「交易」；正式开业揭牌、开张营业看「开市」和「挂匾」。"
        ),
        "挂匾" to TabooEntry("挂牌揭幕", "商贸财物", "公司、商铺正式挂上招牌、匾额或举行揭牌仪式。"),
        "纳财" to TabooEntry("收款进账", "商贸财物", "收账、催收款项、收租金、收货款或存款入账。"),
        "求财" to TabooEntry("理财求财", "商贸财物", "开展理财规划、投资布局、谈合作或申请贷款资金。"),
        "开仓" to TabooEntry("开库出货", "商贸财物", "打开仓库发货、盘点调货或批发商集中出货。"),
        "买车" to TabooEntry("购置车辆", "商贸财物", "选购或提新车、签订购车合同。"),
        "置产" to TabooEntry("买房买地", "商贸财物", "购置房产、商铺、土地等大额不动产。"),
        "雇佣" to TabooEntry("招人用工", "商贸财物", "招聘员工、签劳动合同、请保姆或雇佣装修师傅。"),
        "出货财" to TabooEntry("发货付款", "商贸财物", "对外发出商品货物、结算货款或大额资金支出。"),
        "安机械" to TabooEntry("装机投产", "商贸财物", "安装调试生产设备、工厂机械或大型商用电器。"),
        "安机" to TabooEntry("安装机器", "商贸财物", "与「安机械」相近，指安装、调试各类机器设备。"),
        "造车器" to TabooEntry("制作器具", "手艺农事", "制造、组装交通工具、机械零件或生产工具。"),
        "经络" to TabooEntry("纺织筹划", "手艺农事", "古代指纺织前拉直经纬线，也有筹划布置、理顺业务脉络之意。"),
        "酝酿" to TabooEntry("酿造发酵", "手艺农事", "酿酒、制醋、腌制食品等需要发酵处理的制作活动。"),
        "作染" to TabooEntry("印染布料", "手艺农事", "染布、印染加工或对织物调色上色。"),
        "鼓铸" to TabooEntry("冶炼铸造", "手艺农事", "金属冶炼、铸造铁器或高温锻造作业。"),
        "造船" to TabooEntry("造船修船", "手艺农事", "建造或大修船只、水上交通工具。"),
        "割蜜" to TabooEntry("采收蜂蜜", "农事水利", "养蜂人开箱割取蜂蜜、蜂蜡等农副产品。"),
        "交易" to TabooEntry(
            "买卖成交",
            "商贸财物",
            "大宗买卖、商贸成交、资产过户或重要商业合作达成。",
            tip = "如果是签书面合同或借条，常和「立券」一起看。"
        ),
        "立券" to TabooEntry(
            "签合同协议",
            "商贸财物",
            "签订买卖合同、租房协议、合作契约、借款字据等书面文书。",
            tip = "「交易」偏重买卖成交，「立券」偏重正式签字盖章立下书面凭证。"
        ),
        "赴任" to TabooEntry("入职上任", "商贸财物", "新工作报到、职务调动上任或开始接手新岗位。"),
        "词讼" to TabooEntry("打官司", "商贸财物", "提起诉讼、打官司或处理正式法律纠纷（宜中忌多见）。"),

        // 农事、畜牧与渔猎
        "栽种" to TabooEntry("种植花木", "农事水利", "播种庄稼、栽种果树、绿植花草或移栽盆栽。"),
        "取渔" to TabooEntry("捕鱼垂钓", "农事水利", "捕捞鱼虾、收网或出门钓鱼。"),
        "结网" to TabooEntry("编织渔网", "农事水利", "编织、修补渔网、捕具或制作网兜绳网。"),
        "牧养" to TabooEntry("放牧养殖", "农事水利", "放牧牛羊或日常规模化喂养牲畜家禽。"),
        "安碓磑" to TabooEntry("装石磨碾", "农事水利", "安装石磨、石臼、碾米机等粮食加工设备。"),
        "纳畜" to TabooEntry("添置牲畜", "农事水利", "购买、引入牛羊猪等家畜饲养。"),
        "捕捉" to TabooEntry("抓捕害虫", "农事水利", "捉鼠、除害虫或捕捉走失动物。"),
        "畋猎" to TabooEntry("打猎围猎", "农事水利", "古代指野外狩猎活动，现代少用。"),
        "教牛马" to TabooEntry("驯养牲畜", "农事水利", "训练牛马耕作或驯养宠物的指令与行为习惯。"),
        "断蚁" to TabooEntry("灭白蚁防虫", "日常起居", "除白蚁、治理蚁穴及家庭害虫防治。"),

        // 学习、出行与社交
        "习艺" to TabooEntry("学习技能", "学习职场", "拜师学手艺、参加技能培训或练习乐器、书法等才艺。"),
        "入学" to TabooEntry("入学报到", "学习职场", "孩子开学入园、进入新学校或新培训课程开课。"),
        "出行" to TabooEntry("远行出差", "出行社交", "出远门、旅游、长途自驾或出差办事（普通上下班不算）。"),
        "移徙" to TabooEntry(
            "搬家换租",
            "搬家装修",
            "搬进二手房、出租屋，或从旧住所搬到另一处已有人住过的房子。",
            tip = "和「入宅」区分：搬进全新住宅看「入宅」，租房换房或搬进二手房看「移徙」。"
        ),
        "分居" to TabooEntry("分家单过", "婚恋家庭", "传统指成年子女与父母分家另立门户，不是专指夫妻感情不合。"),
        "见贵" to TabooEntry("拜访重要人", "出行社交", "拜访领导、客户、长辈、专家或重要合作伙伴。"),
        "乘船" to TabooEntry("乘船出行", "出行社交", "乘坐轮船、游船或水上交通工具出门。"),
        "渡水" to TabooEntry("过河涉水", "出行社交", "乘船过河、涉水通行或进行水上活动。"),
        "会亲友" to TabooEntry("聚会见亲友", "出行社交", "拜访亲戚、约老朋友见面聚餐叙旧。"),
        "会友" to TabooEntry("约见朋友", "出行社交", "与朋友小聚、交流叙旧或拓展社交。"),

        // 仪容、健康与日常
        "理发" to TabooEntry("剪发理发", "日常起居", "剪头发、做造型（旧俗尤其讲究婴幼儿第一次剃胎发）。"),
        "剃头" to TabooEntry("剃发修面", "日常起居", "剃光头、刮胡子或为新生儿剃胎毛。"),
        "整手足甲" to TabooEntry("修剪指甲", "日常起居", "修剪手指甲、脚指甲及日常手足护理。"),
        "探病" to TabooEntry("探望病人", "健康医疗", "去医院或家中探望生病的亲友。"),
        "针灸" to TabooEntry("针灸理疗", "健康医疗", "进行中医针灸、艾灸、推拿调理。"),
        "求医" to TabooEntry("看病就医", "健康医疗", "去医院挂号诊断、体检或寻求医生治疗方案。"),
        "治病" to TabooEntry("治疗疾病", "健康医疗", "接受用药、手术、疗程治疗或复诊调理。"),
        "求医疗病" to TabooEntry("看病治疗", "健康医疗", "「求医」与「治病」的合称，指看诊与接受治疗。", tip = "生病了该去医院就去，不要因为黄历写了「忌求医」而延误看病。"),
        "归岫" to TabooEntry("归隐休整", "日常起居", "原意是退隐山林、闭门静养，现代可理解为暂停对外应酬、居家休整。"),

        // 特殊汇总词
        "诸事不宜" to TabooEntry(
            "宜静不宜动",
            "整体提示",
            "表示当日各项冲煞较重，不推荐安排结婚、搬家、开业、签大合同等重大事项。",
            tip = "不是说今天什么都不能干，日常上班、做饭、休息照常进行，重要决定换一天更稳妥。"
        ),
        "馀事勿取" to TabooEntry(
            "只做已列事项",
            "整体提示",
            "除了「宜」里明确列出的几件事外，其他重大事情尽量不要在这一天操办。",
            tip = "常见于节气交替或特定神煞日，意思是「除了上面写的，别的大事先缓缓」。"
        ),
        "无" to TabooEntry("无特别项", "整体提示", "当日没有特别标注的项，按常规节奏生活即可。")
    )

    private val dutyDict: Map<String, DutyEntry> = mapOf(
        "建" to DutyEntry("起头宜稳", false, "万物启始之日，宜出行筹划，不宜动土婚嫁", "「建」为十二建除之首，象征开始与立基。适合制定计划、上任、出行，但传统认为气场刚起、偏强，动土、开仓、嫁娶多避开。"),
        "除" to DutyEntry("适合清理", true, "除旧迎新之日，适合扫除、就医、解除困扰", "「除」意为去除污秽与旧患。非常适合大扫除、断舍离、看病调理、化解矛盾，也适合开启新阶段。"),
        "满" to DutyEntry("喜庆丰盈", true, "圆满丰收之日，适合祈福、聚会、开业收款", "「满」象征充盈与喜庆，适合嫁娶、聚会、开业、收款；但传统提醒「满招损」，不宜盲目扩张、大兴土木。"),
        "平" to DutyEntry("平稳普通", false, "气场平和的一天，适合日常事务与修补", "「平」代表平平稳稳、无大起大落。适合处理日常工作、修路补墙、按部就班推进计划，不适合求险求大突破。"),
        "定" to DutyEntry("适合拍板", true, "稳定落定之日，适合签约、订婚、安稳安排", "「定」寓意尘埃落定、长久稳固。适合签合同、谈妥约定、订婚、入职、购置资产，不适合频繁变动或远行奔波。"),
        "执" to DutyEntry("宜守宜抓", false, "固守执行之日，适合抓落实、催款、修造", "「执」意为掌控与执行。适合按计划推进、修缮检查、追收款项；不宜搬家、出行或随意开张新局。"),
        "破" to DutyEntry("大事从缓", false, "旧局破裂之日，只宜拆除、清理，忌办大事", "「破」为月建相冲之日，波动较大。适合拆除旧物、清理问题或就医排毒；婚礼、开业、搬家、签大合同等大事通常避开。"),
        "危" to DutyEntry("谨慎行事", false, "高处警惕之日，宜谨慎、祭祀，忌冒进", "「危」并不一定代表有危险，而是提醒登高、远行、投资需多加小心。适合求稳、祈福、整理内务，不宜冒险。"),
        "成" to DutyEntry("整体偏吉", true, "成就圆满之日，适合结婚、开业、签约、搬家", "「成」是十二建除里最受欢迎的吉日之一，象征事成有望。大多数正事如嫁娶、开业、入宅、交易、入学都适合考虑这一天。"),
        "收" to DutyEntry("宜收不宜放", true, "收获纳藏之日，适合收款、置产、整理归档", "「收」意为收成与入库。适合催收账款、结项收尾、存钱、购置物品、收获成果；不宜大额出货放贷或开启新工程。"),
        "开" to DutyEntry("适合开启", true, "万象通达之日，适合开张、搬家、上任、出行", "「开」代表打开局面、顺畅启动。适合开业、挂匾、搬新家、入职、求学、谈新合作，是常用的吉日类型。"),
        "闭" to DutyEntry("宜静不宜动", false, "闭藏收口之日，适合修补、休整，忌开张远行", "「闭」意为封闭收藏、蓄势待发。适合补漏、塞穴、存钱、休息复盘，不宜开业、签大合同、远行或办喜事。")
    )

    private val twelveStarDict: Map<String, TwelveStarEntry> = mapOf(
        "青龙" to TwelveStarEntry("贵人相助，百事顺遂", "六黄道吉神之首，象征光明顺畅、贵人扶助，婚嫁、开业、签约、搬家等大事多为上选。"),
        "明堂" to TwelveStarEntry("气象开明，宜办喜事", "黄道吉神，象征厅堂光明、名正言顺。适合婚庆、会友、见贵、上任及正式公开的仪式。"),
        "天刑" to TwelveStarEntry("易生口角，慎防纠纷", "黑道凶神，提醒注意规则、合同细节和情绪控制，避免争执或违章。日常按规矩办事即可。"),
        "朱雀" to TwelveStarEntry("慎防误会与口舌", "黑道值神，易有传话偏差、文书出错或争吵。发重要邮件、签合同多核对两遍更稳妥。"),
        "金匮" to TwelveStarEntry("利财积蓄，宜办正事", "黄道吉神，「匮」指存放财物的箱柜。适合收款、存钱、开市、婚嫁及置办重要家产。"),
        "天德" to TwelveStarEntry("温和吉利，逢凶化吉", "黄道吉神，德行庇佑之象。适合祈福、合作、婚恋、迁居等求稳求顺的事情。"),
        "白虎" to TwelveStarEntry("气场刚猛，防磕碰急躁", "黑道值神，提醒开车出行、操作工具或做高风险决策时放慢节奏、多注意安全。"),
        "玉堂" to TwelveStarEntry("体面吉利，宜喜宜商", "黄道吉神，象征清雅体面、事事和顺。适合搬家、开业、签协议、会见重要人士。"),
        "天牢" to TwelveStarEntry("推进易卡顿，宜低调", "黑道值神，象征约束与迟滞。这一天推进新计划容易遇阻，适合修补、清理、复盘旧事。"),
        "玄武" to TwelveStarEntry("留意财物防遗失", "黑道值神，提醒管好随身财物、信息隐私和合同条款，避免轻信夸大承诺。"),
        "司命" to TwelveStarEntry("稳中有吉，宜祈福签约", "黄道吉神，象征安定与守护。适合求医、祈福、安居、订盟及稳步推进的正事。"),
        "勾陈" to TwelveStarEntry("办事易拖延，忌急躁", "黑道值神，多主反复拉扯、手续繁琐。重要事务多留缓冲时间，忌争执强推。")
    )

    private val mansionDict: Map<String, MansionEntry> = mapOf(
        "角" to MansionEntry("角木蛟", "东方青龙第一宿。多主开始、兴建与喜庆，传统视为适合婚嫁、开业、出行之宿。"),
        "亢" to MansionEntry("亢金龙", "东方青龙第二宿。气势偏刚，传统多提醒大事谨慎，婚嫁和起造常避开。"),
        "氐" to MansionEntry("氐土貉", "东方青龙第三宿。意为根基、宅邸，传统视为多有阻力，重要喜事常另选他日。"),
        "房" to MansionEntry("房日兔", "东方青龙第四宿。象征房屋与团圆，适合搬家、装修、结婚、聚会等喜事。"),
        "心" to MansionEntry("心月狐", "东方青龙第五宿。星象偏急，传统多主张低调休整，不宜举办大型庆典或冒险。"),
        "尾" to MansionEntry("尾火虎", "东方青龙第六宿。象征收尾与开局交替，适合婚嫁、开张、修缮等正事。"),
        "箕" to MansionEntry("箕水豹", "东方青龙第七宿。有扬弃清理之象，适合扫除、修整、整理财物与开库。"),
        "斗" to MansionEntry("斗木獬", "北方玄武第一宿。主度量与财谷，传统多用于开业、置产、建造、签约等。"),
        "牛" to MansionEntry("牛金牛", "北方玄武第二宿。主勤勉劳作，传统视作偏稳之宿，婚嫁或大动土木多小心。"),
        "女" to MansionEntry("女土蝠", "北方玄武第三宿。偏静收敛，适合学习、整理内务、休养，大型庆典多避让。"),
        "虚" to MansionEntry("虚日鼠", "北方玄武第四宿。意为空旷静藏，传统多提醒不宜办开业、搬家等求兴旺之事。"),
        "危" to MansionEntry("危月燕", "北方玄武第五宿。提醒登高、涉水、投资保持谨慎，适合祈福和日常工作。"),
        "室" to MansionEntry("室火猪", "北方玄武第六宿。又称营室，主建房安居，传统视为搬家、装修、婚嫁良宿。"),
        "壁" to MansionEntry("壁水貐", "北方玄武第七宿。主文章图书与安宅，适合学习、开业、婚恋、修造。"),
        "奎" to MansionEntry("奎木狼", "西方白虎第一宿。主文教与秩序，传统提醒婚庆出行多做准备，求稳为先。"),
        "娄" to MansionEntry("娄金狗", "西方白虎第二宿。主聚合与收获，适合聚会、签约、开业、嫁娶、农事。"),
        "胃" to MansionEntry("胃土雉", "西方白虎第三宿。主粮仓与积蓄，适合纳财、开业、置产、搬家及宴请。"),
        "昴" to MansionEntry("昴日鸡", "西方白虎第四宿。主收束与警觉，传统多建议大事从缓，日常事务照常即可。"),
        "毕" to MansionEntry("毕月乌", "西方白虎第五宿。主完满与安定，适合婚嫁、开业、装修、修造等吉庆之事。"),
        "觜" to MansionEntry("觜火猴", "西方白虎第六宿。主口才与表达，传统提醒慎防口舌争执，重要决策缓一缓。"),
        "参" to MansionEntry("参水猿", "西方白虎第七宿。主果断与行动，适合洽谈、出行、求财、修造，忌半途而废。"),
        "井" to MansionEntry("井木犴", "南方朱雀第一宿。主水泉与生机，适合修整、种植、开业、祈福与常规办事。"),
        "鬼" to MansionEntry("鬼金羊", "南方朱雀第二宿。偏向祭祀与追思，传统多避开嫁娶、搬家、开业等喜庆活动。"),
        "柳" to MansionEntry("柳土獐", "南方朱雀第三宿。象征枝叶散漫，传统建议重大决策谨慎，宜处理日常事务。"),
        "星" to MansionEntry("星日马", "南方朱雀第四宿。主明亮与变动，适合出行或日常事务，婚庆大造多另择吉日。"),
        "张" to MansionEntry("张月鹿", "南方朱雀第五宿。主舒展与喜庆，适合嫁娶、聚会、开业、挂匾、装修。"),
        "翼" to MansionEntry("翼火蛇", "南方朱雀第六宿。偏重静养与收尾，适合学习、整理，不建议盲目冒险扩产。"),
        "轸" to MansionEntry("轸水蚓", "南方朱雀第七宿。主车马与收成，适合出行、交易、置产、搬家及收尾总结。")
    )

    private val directionMeaningMap: Map<String, Pair<String, String>> = mapOf(
        "喜神" to ("喜庆人缘方位" to "传统用于迎亲、求婚、聚会、表白或拜访亲友时朝向或优先选择的方位，图个喜气好兆头。"),
        "财神" to ("求财洽谈方位" to "商贸谈判、见客户、开业迎客或规划理财时可参考的方位。"),
        "福神" to ("平安福气方位" to "祈福、散步出行、居家休闲或希望诸事平顺时参考的方位。"),
        "阳贵" to ("日间贵人方位" to "白天（阳时）拜访领导、长辈、专家或寻求合作帮扶时参考的方位。"),
        "阴贵" to ("夜间贵人方位" to "傍晚或夜间社交、洽谈、寻求支持时参考的方位。")
    )

    private val clashRegex = Regex("冲(.)\\s*煞(.+)")

    val READING_GUIDE_STEPS: List<ReadingGuideStep> = listOf(
        ReadingGuideStep(
            step = 1,
            title = "先看大局：黄道/黑道 + 建除",
            description = "不用一上来盯着几十个词。先看顶部白话总评和「值神/建除」：像青龙、明堂、金匮、玉堂这类黄道日，搭配「成、开、定、收」，整体偏顺；遇到「破、闭」或黑道日，大事尽量从缓。"
        ),
        ReadingGuideStep(
            step = 2,
            title = "再看大事：宜 / 忌",
            description = "点一下「白话」开关就能把古词换成现代说法。重点看自己当天要做的事（比如结婚、搬家、装修、开业、签合同）在不在「宜」或「忌」里；不确定的词直接点一下看解释，避免把「破土」当成装修。"
        ),
        ReadingGuideStep(
            step = 3,
            title = "核对生肖与方位：冲煞",
            description = "「冲兔 煞东」意思是当天与属兔的人气场相冲，办大事多留心；「煞东」指当天大事尽量避开朝东行或动工。普通通勤、居家休息不受影响。"
        ),
        ReadingGuideStep(
            step = 4,
            title = "挑具体时间：时辰吉凶",
            description = "如果某天整体一般，但事情确实要在那天办，就在「时辰吉凶」里挑一个白天的「吉」时来签字、出发或开工，比纠结一整天更实用。"
        )
    )

    const val READING_GUIDE_NOTE =
        "黄历属于传统文化与民俗参考，并非科学预测。遇到看病、上班、重要应急等现实需求时，请优先按实际情况安排，不必因为某个词条焦虑。"

    fun hasTaboo(term: String): Boolean = tabooDict.containsKey(term)
    fun hasDuty(name: String): Boolean = dutyDict.containsKey(name.removeSuffix("日"))
    fun hasTwelveStar(name: String): Boolean = twelveStarDict.containsKey(name)
    fun hasTwentyEightStar(fullText: String): Boolean =
        fullText.isNotEmpty() && mansionDict.containsKey(fullText.take(1))

    fun plainLabelForTaboo(term: String): String {
        return tabooDict[term]?.plainLabel ?: term
    }

    fun explainTaboo(term: String): AlmanacTermExplanation {
        val entry = tabooDict[term]
        if (entry != null) {
            return AlmanacTermExplanation(
                title = term,
                plainLabel = entry.plainLabel,
                category = entry.category,
                summary = entry.plainLabel,
                detail = entry.meaning,
                tip = entry.tip
            )
        }
        return AlmanacTermExplanation(
            title = term,
            plainLabel = null,
            category = "黄历词条",
            summary = "传统黄历用语",
            detail = "该词条表示「$term」相关的传统事务，一般按自身实际需要安排即可。"
        )
    }

    fun explainDuty(dutyText: String): AlmanacTermExplanation {
        val key = dutyText.removeSuffix("日")
        val entry = dutyDict[key]
        return if (entry != null) {
            AlmanacTermExplanation(
                title = "建除 · ${key}日",
                plainLabel = entry.shortMood,
                category = "十二建除",
                summary = entry.summary,
                detail = entry.detail,
                tip = "十二建除是把「建、除、满、平、定、执、破、危、成、收、开、闭」十二个字轮流配给每一天，用来粗看当天的气场节奏。"
            )
        } else {
            AlmanacTermExplanation(
                title = "建除 · $dutyText",
                plainLabel = null,
                category = "十二建除",
                summary = "当日建除值日标记",
                detail = "传统用来判断当天偏宜启动、守成还是清理。"
            )
        }
    }

    fun explainTwelveStar(starName: String, ecliptic: String, luck: String): AlmanacTermExplanation {
        val entry = twelveStarDict[starName]
        val isLucky = luck == "吉"
        return AlmanacTermExplanation(
            title = "值神 · $starName",
            plainLabel = "$ecliptic${if (isLucky) "吉" else "凶"}",
            category = "十二值神",
            summary = entry?.summary ?: "当日值班星神（$ecliptic$luck）",
            detail = entry?.detail ?: "黄道日整体偏顺，黑道日提醒行事多留心、大事求稳。",
            tip = "黄道六神（青龙、明堂、金匮、天德、玉堂、司命）偏吉；黑道六神（天刑、朱雀、白虎、天牢、玄武、勾陈）偏慎。"
        )
    }

    fun explainTwentyEightStar(fullText: String): AlmanacTermExplanation {
        val key = fullText.take(1)
        val entry = mansionDict[key]
        val luckHint = when {
            fullText.endsWith("吉") -> "此日星宿判为「吉」，整体较适合推进正事。"
            fullText.endsWith("凶") -> "此日星宿判为「凶」，重大喜事可结合建除、宜忌综合判断。"
            else -> ""
        }
        return AlmanacTermExplanation(
            title = "星宿 · ${entry?.fullName ?: fullText}",
            plainLabel = fullText.substringAfter(" · ", ""),
            category = "二十八星宿",
            summary = fullText,
            detail = listOfNotNull(entry?.detail, luckHint.takeIf { it.isNotEmpty() }).joinToString("\n\n"),
            tip = "二十八星宿是古人划分天球的坐标系统，黄历中主要作为辅助参考，权重低于「值神、建除、宜忌」。"
        )
    }

    fun explainClash(clashSummary: String): AlmanacTermExplanation {
        val match = clashRegex.find(clashSummary)
        if (match != null) {
            val zodiac = match.groupValues[1]
            val direction = match.groupValues[2].trim()
            return AlmanacTermExplanation(
                title = "冲煞 · $clashSummary",
                plainLabel = "冲属$zodiac · 避${direction}方",
                category = "生肖与方位",
                summary = "属$zodiac 今日逢冲，大事尽量避开$direction 方向",
                detail = "「冲$zodiac」指今日地支与生肖「$zodiac」相冲，属$zodiac 的人这一天处理重要谈判、长途出行或签大合同时建议多核对细节、放慢节奏。\n\n「煞$direction」指今日不利的气场集中在「$direction」方，传统上搬家、动土或办仪式时尽量不要朝正$direction 方向开启。",
                tip = "逢冲并不等于一定会倒霉，日常上班、正常生活照常进行就好。"
            )
        }
        return AlmanacTermExplanation(
            title = "冲煞 · $clashSummary",
            plainLabel = null,
            category = "生肖与方位",
            summary = "当日相冲生肖与不利方位",
            detail = "「冲」指与当天干支相冲的生肖，「煞」指大事尽量避开的方位。"
        )
    }

    fun explainNaYin(naYin: String): AlmanacTermExplanation {
        return AlmanacTermExplanation(
            title = "纳音 · $naYin",
            plainLabel = naYin.lastOrNull()?.let { "五行属$it" },
            category = "六十甲子纳音",
            summary = "当日干支对应的五行属性：$naYin",
            detail = "古人将六十个干支组合配成三十组「纳音五行」（如海中金、炉中火、城头土等），用来形容这一天五行气场的质地。它主要用于传统命理合参，平时看日历了解即可。"
        )
    }

    fun explainMoonPhase(phase: String): AlmanacTermExplanation {
        return AlmanacTermExplanation(
            title = "月相 · $phase",
            plainLabel = null,
            category = "天文月相",
            summary = "当天月亮的盈亏形态",
            detail = "月相反映农历日期中太阳、地球与月球的相对位置：初一附近为「新月/朔」，初七八为「上弦」，十五十六为「望月/满月」，廿二廿三为「下弦」。"
        )
    }

    fun explainDirection(godTitle: String, direction: String): AlmanacTermExplanation {
        val (shortDesc, detail) = directionMeaningMap[godTitle]
            ?: ("传统吉神方位" to "传统习俗中用于祈福或办大事时的参考方位。")
        return AlmanacTermExplanation(
            title = "$godTitle · $direction",
            plainLabel = shortDesc,
            category = "吉神方位",
            summary = "今日「$godTitle」在$direction 方",
            detail = detail,
            tip = "方位是按当天「日天干」推算的，适合开业、迎亲、拜访时当个好彩头，不用刻意绕远路。"
        )
    }

    fun explainPengZu(pengZu: String): AlmanacTermExplanation {
        return AlmanacTermExplanation(
            title = "彭祖百忌",
            plainLabel = "当日处事口诀",
            category = "传统谚语",
            summary = pengZu,
            detail = "「彭祖百忌」是按当天干支组合编成的两句顺口溜，分别提醒天干和地支对应不宜做的事。比如「甲不开仓」「子不问卜」，属于古人总结的择日提醒口诀。",
            tip = "现代生活中把它当成一句提醒谨慎处事的传统谚语来看即可。"
        )
    }

    fun explainFetusPosition(fetusPosition: String): AlmanacTermExplanation {
        return AlmanacTermExplanation(
            title = "胎神占方",
            plainLabel = "孕期居家旧俗",
            category = "传统民俗",
            summary = fetusPosition,
            detail = "传统认为每天有一位「胎神」停留在宅舍不同位置，民间旧俗会在家中有孕妇时，避免在对应方位敲打、拆墙或大幅挪动家具，图个安心。",
            tip = "这属于老一辈流传下来的安胎民俗，并非医学禁忌。家里注意安全、避免装修噪音粉尘才是关键。"
        )
    }

    fun explainGods(isAuspicious: Boolean, gods: List<String>): AlmanacTermExplanation {
        val title = if (isAuspicious) "吉神宜趋" else "凶煞宜忌"
        val cleanList = gods.filter { it.isNotBlank() && it != "无" }
        val text = if (cleanList.isEmpty()) "无" else cleanList.joinToString("、")
        return AlmanacTermExplanation(
            title = title,
            plainLabel = if (isAuspicious) "今日帮手神煞" else "今日留意神煞",
            category = "神煞参考",
            summary = text,
            detail = if (isAuspicious) {
                "「吉神宜趋」汇总了当天偏向有利的传统星神名号，它们共同支撑了「宜」里列出的活动。"
            } else {
                "「凶煞宜忌」汇总了当天偏于克制、冲动的传统星神名号，对应的注意事项已经直接体现在「忌」里了。"
            },
            tip = "这些星神名称多源自古天文历法，看懂「宜/忌」和顶部白话总评即可，不必逐个死记硬背。"
        )
    }

    fun buildPlainSummary(almanac: AlmanacDetailModel): AlmanacPlainSummary {
        val dutyKey = almanac.duty.removeSuffix("日")
        val dutyEntry = dutyDict[dutyKey]
        val isLuckyStar = almanac.twelveStarLuck == "吉"
        val isFavorableDuty = dutyEntry?.isFavorable ?: isLuckyStar

        val moodBadge = when {
            isLuckyStar && isFavorableDuty -> "偏吉"
            !isLuckyStar && !isFavorableDuty -> "宜稳"
            else -> "平缓"
        }

        val headline = when {
            isLuckyStar && isFavorableDuty ->
                "${almanac.twelveStarEcliptic}「$dutyKey」日 · 整体偏吉，适合推进正事"
            !isLuckyStar && !isFavorableDuty ->
                "${almanac.twelveStarEcliptic}「$dutyKey」日 · 大事从缓，宜稳不宜折腾"
            isLuckyStar ->
                "${almanac.twelveStarEcliptic}「$dutyKey」日 · 大局尚可，${dutyEntry?.shortMood ?: "按部就班"}"
            else ->
                "${almanac.twelveStarEcliptic}「$dutyKey」日 · 小事照常，${dutyEntry?.shortMood ?: "重要决定多核对"}"
        }

        val points = buildList {
            // 1. 适合做的事
            val rawRecs = almanac.recommends.filter { it.isNotBlank() && it != "无" }
            if (rawRecs.isEmpty() || rawRecs.first() == "诸事不宜") {
                add("适合：今日无特别推荐大事，按部就班处理日常即可")
            } else {
                val plainRecs = rawRecs
                    .map { plainLabelForTaboo(it) }
                    .distinct()
                    .take(4)
                add("适合：${plainRecs.joinToString("、")}")
            }

            // 2. 冲煞提醒
            val clashMatch = clashRegex.find(almanac.clashSummary)
            if (clashMatch != null) {
                val zodiac = clashMatch.groupValues[1]
                val direction = clashMatch.groupValues[2].trim()
                add("提醒：属$zodiac 今日逢冲，重要决定多留心；大事尽量避开$direction 方")
            } else {
                add("提醒：${almanac.clashSummary}")
            }

            // 3. 白天吉时（07:00-21:00，对应 index 4..10），若无则回退到全部吉时
            val daytimeLucky = almanac.hours.filter { it.isAuspicious && it.index in 4..10 }
            val chosenHours = daytimeLucky.ifEmpty { almanac.hours.filter { it.isAuspicious } }.take(3)
            if (chosenHours.isNotEmpty()) {
                val label = if (daytimeLucky.isNotEmpty()) "白天吉时" else "吉时参考"
                val formatted = chosenHours.joinToString("、") { "${it.timeRange}（${it.branchName}）" }
                add("$label：$formatted")
            }
        }

        return AlmanacPlainSummary(
            headline = headline,
            moodBadge = moodBadge,
            isPositive = isLuckyStar && isFavorableDuty,
            points = points
        )
    }
}
