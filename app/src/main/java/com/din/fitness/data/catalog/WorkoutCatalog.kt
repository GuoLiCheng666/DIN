package com.din.fitness.data.catalog

enum class WorkoutCategory(val label: String) {
    ALL("全部"),
    FAT_BURN("燃脂"),
    STRENGTH("力量"),
    CARDIO("有氧"),
    MOBILITY("舒缓拉伸")
}

data class WorkoutStep(
    val title: String,
    val durationSeconds: Int,
    val guidance: String,
    val isRest: Boolean = false
)

data class WorkoutCourse(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: WorkoutCategory,
    val difficulty: String,
    val defaultMinutes: Int,
    val caloriesPerMinute: Float,
    val accentColorHex: Long,
    val warmUpTip: String,
    val precautions: String,
    val targetMuscles: List<String>,
    val steps: List<WorkoutStep>
) {
    fun estimatedCalories(minutes: Int = defaultMinutes): Int =
        (minutes * caloriesPerMinute).toInt().coerceAtLeast(10)
}

/**
 * 精选本土化中文健身课程库（参考公共领域 free-exercise-db 结构，完全离线可用、无 YouTube 依赖）
 */
object WorkoutCatalog {
    val courses: List<WorkoutCourse> = listOf(
        WorkoutCourse(
            id = "hiit_morning",
            name = "15 分钟唤醒燃脂 HIIT",
            subtitle = "无器械居家高效燃脂，开启元气一天",
            category = WorkoutCategory.FAT_BURN,
            difficulty = "中等",
            defaultMinutes = 15,
            caloriesPerMinute = 10.5f,
            accentColorHex = 0xFFF26D4BL,
            warmUpTip = "先做 2 分钟原地高抬腿与肩颈绕环，让心率平稳上升。",
            precautions = "落地时膝盖微屈缓冲，若感觉头晕或呼吸困难请随时切入休息模式。",
            targetMuscles = listOf("全身", "核心", "心肺"),
            steps = listOf(
                WorkoutStep("开合跳热身", 45, "保持脚尖轻盈落地，双臂自然向上画弧", false),
                WorkoutStep("深呼吸调整", 15, "鼻吸口呼，抖动放松双腿", true),
                WorkoutStep("徒手深蹲", 45, "臀部向后坐，膝盖与脚尖同向，挺胸收腹", false),
                WorkoutStep("组间休息", 15, "小口补水，准备下一组", true),
                WorkoutStep("登山跑", 45, "双手撑在肩部正下方，核心收紧交替提膝", false),
                WorkoutStep("组间休息", 15, "放松手腕，平稳呼吸", true),
                WorkoutStep("平板支撑", 45, "头、背、臀呈一条直线，不要塌腰或憋气", false),
                WorkoutStep("放松拉伸", 60, "站立拉伸大腿前侧与小腿，让心率自然回落", true)
            )
        ),
        WorkoutCourse(
            id = "yoga_stretch",
            name = "20 分钟舒缓流瑜伽",
            subtitle = "释放久坐肩颈僵硬，柔韧与呼吸兼顾",
            category = WorkoutCategory.MOBILITY,
            difficulty = "轻松",
            defaultMinutes = 20,
            caloriesPerMinute = 3.8f,
            accentColorHex = 0xFF2F9E77L,
            warmUpTip = "铺好瑜伽垫，先盘腿静坐 1 分钟，将注意力放回一呼一吸。",
            precautions = "拉伸以“温和酸胀”为度，切忌强行压腿或耸肩憋气。",
            targetMuscles = listOf("脊柱", "肩颈", "髋部"),
            steps = listOf(
                WorkoutStep("猫牛式唤醒脊柱", 60, "吸气抬头塌腰，呼气拱背低头，配合呼吸节拍", false),
                WorkoutStep("下犬式伸展", 60, "双手推地延展背部，脚跟温柔下踩不必勉强着地", false),
                WorkoutStep("婴儿式放松", 30, "臀部坐向脚跟，额头轻触垫面彻底放松肩颈", true),
                WorkoutStep("低弓步开髋（左侧）", 60, "前膝不超过脚踝，感受后侧大腿前侧柔和拉伸", false),
                WorkoutStep("低弓步开髋（右侧）", 60, "保持骨盆摆正，呼吸深沉均匀", false),
                WorkoutStep("仰卧扭转收尾", 60, "双肩贴垫，膝盖倒向一侧释放下背部压力", true)
            )
        ),
        WorkoutCourse(
            id = "core_sculpt",
            name = "12 分钟居家核心强化",
            subtitle = "稳定腰腹力量，改善体态与含胸驼背",
            category = WorkoutCategory.STRENGTH,
            difficulty = "中等",
            defaultMinutes = 12,
            caloriesPerMinute = 6.8f,
            accentColorHex = 0xFFE68A2EL,
            warmUpTip = "先做 1 分钟死虫式激活深层腹横肌，避免发力代偿到下腰。",
            precautions = "卷腹时下巴与胸口留一拳距离，不要用手猛拉后颈。",
            targetMuscles = listOf("腹直肌", "腹横肌", "下背部"),
            steps = listOf(
                WorkoutStep("死虫式控制", 45, "下腰始终紧贴垫面，缓慢对侧伸展手脚", false),
                WorkoutStep("短暂休息", 15, "仰卧抖动双腿，放松髋屈肌", true),
                WorkoutStep("基础卷腹", 45, "呼气时卷起肩胛骨离开垫面，感受腹部折叠", false),
                WorkoutStep("短暂休息", 15, "保持腹式呼吸", true),
                WorkoutStep("臀桥稳定", 45, "脚跟发力抬臀，顶峰夹紧臀部停顿 1 秒", false),
                WorkoutStep("侧平板支撑", 45, "肘部在肩正下方，抬高侧腰不塌陷", false)
            )
        ),
        WorkoutCourse(
            id = "easy_jog",
            name = "30 分钟轻松慢跑 / 超慢跑",
            subtitle = "低心率有氧燃脂，边跑边能聊天不痛苦",
            category = WorkoutCategory.CARDIO,
            difficulty = "轻松",
            defaultMinutes = 30,
            caloriesPerMinute = 8.2f,
            accentColorHex = 0xFF3A9BDCL,
            warmUpTip = "前 3 分钟快走热身，活动脚踝与膝关节。",
            precautions = "保持小步幅、高步频（约 180 步/分），落地轻柔减少膝盖冲击。",
            targetMuscles = listOf("下肢", "心肺耐力"),
            steps = listOf(
                WorkoutStep("快走热身", 180, "摆臂自然放松，逐步进入有氧状态", false),
                WorkoutStep("匀速轻松跑", 600, "保持微笑节奏，呼吸以“两步一吸、两步一呼”为佳", false),
                WorkoutStep("中途补水调整", 30, "放慢脚步小口喝水，检查双肩是否放松", true),
                WorkoutStep("稳态有氧续航", 600, "身体微倾，保持轻盈步频", false),
                WorkoutStep("慢走冷身拉伸", 180, "不要立刻坐下，慢走让心率平缓下降", true)
            )
        ),
        WorkoutCourse(
            id = "upper_body_tone",
            name = "18 分钟上肢与美背塑形",
            subtitle = "改善圆肩驼背，徒手或两瓶矿泉水就能练",
            category = WorkoutCategory.STRENGTH,
            difficulty = "中等",
            defaultMinutes = 18,
            caloriesPerMinute = 6.2f,
            accentColorHex = 0xFFD96B52L,
            warmUpTip = "做 1 分钟扩胸运动和肩胛骨后缩练习，唤醒背部肌群。",
            precautions = "动作宁慢勿快，避免耸肩借力；俯卧撑可选择跪姿降低门槛。",
            targetMuscles = listOf("背部", "胸肌", "肩臂"),
            steps = listOf(
                WorkoutStep("跪姿/标准俯卧撑", 45, "核心收紧，大臂与躯干呈约 45 度夹角", false),
                WorkoutStep("组间休息", 20, "甩手放松三角肌前束", true),
                WorkoutStep("俯卧 YTWL 练背", 50, "夹紧肩胛骨，颈部自然延长不仰头", false),
                WorkoutStep("组间休息", 20, "深呼吸调整节奏", true),
                WorkoutStep("靠墙天使伸展", 45, "后背与手臂贴墙缓慢上下滑动，打开胸腔", false),
                WorkoutStep("三头肌臂屈伸", 45, "背对稳固椅子缓慢下放，感受大臂后侧发力", false)
            )
        ),
        WorkoutCourse(
            id = "rope_skip",
            name = "10 分钟间歇跳绳燃脂",
            subtitle = "碎片时间极速燃脂，支持无绳模式",
            category = WorkoutCategory.FAT_BURN,
            difficulty = "进阶",
            defaultMinutes = 10,
            caloriesPerMinute = 11.5f,
            accentColorHex = 0xFFEA5B4CL,
            warmUpTip = "充分绕环脚踝与手腕，穿缓震好的运动鞋在软垫上进行。",
            precautions = "只需跳起 2~3 厘米即可，前脚掌轻落，避免全脚掌硬砸地面。",
            targetMuscles = listOf("小腿", "心肺", "协调性"),
            steps = listOf(
                WorkoutStep("第一组轻快跳绳", 60, "手腕发力摇绳，大臂贴近身体两侧", false),
                WorkoutStep("原地踏步休息", 30, "不要完全静止，保持轻踏步平复呼吸", true),
                WorkoutStep("第二组节奏跳绳", 60, "目视前方，核心微收保持稳定", false),
                WorkoutStep("原地踏步休息", 30, "放松小腿肌肉", true),
                WorkoutStep("第三组冲刺跳绳", 60, "保持连贯，失误了笑着接着跳就好", false),
                WorkoutStep("小腿深度拉伸", 90, "扶墙弓箭步拉伸小腿肚，防止次日紧绷", true)
            )
        ),
        WorkoutCourse(
            id = "sleep_meditation",
            name = "10 分钟睡前放松冥想",
            subtitle = "放空大脑杂念，用呼吸迎接高质量睡眠",
            category = WorkoutCategory.MOBILITY,
            difficulty = "轻松",
            defaultMinutes = 10,
            caloriesPerMinute = 1.6f,
            accentColorHex = 0xFF7B6CF6L,
            warmUpTip = "调暗房间灯光，手机调至静音，舒适平躺或靠坐。",
            precautions = "走神了没关系，觉察到之后温柔地把注意力带回呼吸即可。",
            targetMuscles = listOf("神经放松", "呼吸系统"),
            steps = listOf(
                WorkoutStep("4-7-8 舒缓呼吸", 120, "鼻吸 4 秒，轻屏 7 秒，口呼 8 秒，让副交感神经启动", false),
                WorkoutStep("全身渐进式扫描", 240, "从额头、下颌、双肩到脚趾，逐一感受松沉感", false),
                WorkoutStep("静心留白", 120, "允许思绪像云一样飘过，安心准备入睡", true)
            )
        ),
        WorkoutCourse(
            id = "lower_body_glutes",
            name = "16 分钟下肢臀腿塑形",
            subtitle = "稳固下盘力量，提升日常基础代谢",
            category = WorkoutCategory.STRENGTH,
            difficulty = "中等",
            defaultMinutes = 16,
            caloriesPerMinute = 7.6f,
            accentColorHex = 0xFF5C8D6BL,
            warmUpTip = "先做 1 分钟髋关节绕环与浅蹲，激活臀中肌。",
            precautions = "弓步蹲时膝盖不要内扣，重心均匀分布在全脚掌。",
            targetMuscles = listOf("臀大肌", "股四头肌", "腘绳肌"),
            steps = listOf(
                WorkoutStep("相扑宽距深蹲", 45, "双脚宽于肩部、脚尖外展，感受大腿内侧与臀部发力", false),
                WorkoutStep("组间休息", 20, "抖动双腿恢复体力", true),
                WorkoutStep("交替后撤弓步", 50, "上半身保持直立，后膝轻触接近地面", false),
                WorkoutStep("组间休息", 20, "补充呼吸", true),
                WorkoutStep("单腿臀桥（左右交替）", 50, "顶峰停顿 1 秒，避免腰椎反弓", false),
                WorkoutStep("臀腿拉伸收尾", 60, "仰卧 4 字拉伸释放臀部酸胀", true)
            )
        ),
        WorkoutCourse(
            id = "cycling_cardio",
            name = "25 分钟动感单车 / 户外骑行",
            subtitle = "对膝盖友好的低冲击有氧训练",
            category = WorkoutCategory.CARDIO,
            difficulty = "中等",
            defaultMinutes = 25,
            caloriesPerMinute = 9.0f,
            accentColorHex = 0xFF2B8CC4L,
            warmUpTip = "先检查车座高度：踏板踩到最低点时膝盖保持微弯约 15 度。",
            precautions = "户外骑行务必佩戴头盔，室内单车注意及时补水与擦汗。",
            targetMuscles = listOf("股四头肌", "臀部", "心肺"),
            steps = listOf(
                WorkoutStep("低阻力热身骑行", 180, "保持 70~80 踏频，让双腿热起来", false),
                WorkoutStep("中阻力稳态巡航", 480, "核心微收，手肘微屈不要死压车把", false),
                WorkoutStep("缓速恢复", 60, "调低阻力深呼吸并补水", true),
                WorkoutStep("爬坡冲刺区间", 300, "适当加阻，感受腿部均匀发力", false),
                WorkoutStep("低阻放松冷身", 180, "平稳降速直至心率回落", true)
            )
        ),
        WorkoutCourse(
            id = "desk_break",
            name = "8 分钟办公/学习间隙拉伸",
            subtitle = "工位旁站立即可完成，告别僵硬腰酸",
            category = WorkoutCategory.MOBILITY,
            difficulty = "轻松",
            defaultMinutes = 8,
            caloriesPerMinute = 2.6f,
            accentColorHex = 0xFF47A688L,
            warmUpTip = "起身离开椅子，双脚与肩同宽放松站立。",
            precautions = "颈部拉伸动作务必缓慢轻柔，切忌快速甩头。",
            targetMuscles = listOf("颈部", "胸椎", "腰部"),
            steps = listOf(
                WorkoutStep("颈部侧屈放松", 45, "耳垂缓慢靠向同侧肩膀，对侧手自然下沉", false),
                WorkoutStep("双手背后交握开胸", 45, "向后打开双肩，深吸气扩张胸腔", false),
                WorkoutStep("站立侧弯拉伸", 45, "单臂过顶向侧方延展，舒展侧腰", false),
                WorkoutStep("小腿提踵激活循环", 45, "缓慢踮起脚尖再落下，促进久坐下肢回流", false)
            )
        )
    )

    fun findById(id: String): WorkoutCourse =
        courses.firstOrNull { it.id == id } ?: courses.first()
}
