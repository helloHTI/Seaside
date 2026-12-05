package com.seaside.showcase.core

import androidx.compose.runtime.compositionLocalOf
import com.seaside.showcase.ui.i18n.AppLanguage

/** Every visible string in one place, in both languages. */
class Strings(val language: AppLanguage) {

    private val zh = language == AppLanguage.ZH

    fun t(zhText: String, enText: String) = if (zh) zhText else enText

    /** 「返回动效」诊断行的标题与说明：让每台机器都能看到自己命中的是哪一档。 */
    val backMotionLabel get() = t("返回动效", "Back motion")
    fun backMotionDetail(summary: String) = t(
        "当前策略：$summary。各家 ROM 只在 AOSP 系下发跟手帧，其余按该系统整窗返场的时长演一段短、淡的收尾。",
        "Active profile: $summary. Only AOSP ROMs deliver follow-finger frames; the rest play a short, fading exit timed to their own window animation."
    )

    // ---------------------------------------------------------------- 首次引导

    val guidePerfTitle get() = t("先给这台机器做个体检", "A quick check of this device")
    val guidePerfBody get() = t(
        "会跑一段三秒左右的满屏模糊压力画面，量真实帧间隔。分数够高就推荐液态玻璃，吃紧就建议 Material You。",
        "A three-second full-screen blur stress pass measures real frame times. A high score recommends Liquid Glass; a low one suggests Material You."
    )
    val guideAssess get() = t("开始体检", "Run the check")
    val guideAssessing get() = t("正在采样帧…", "Sampling frames…")
    val guideScore get() = t("综合分", "Score")
    val guideJank get() = t("卡顿率", "Jank")
    val guideNext get() = t("下一步", "Next")
    val guideKeep get() = t("保持当前", "Keep current")
    val guideDone get() = t("开始使用", "Start")
    fun guideApply(style: String) = t("采用 $style", "Use $style")
    fun guideVerdict(tier: String, ramMb: Int, cores: Int, glass: Boolean): String {
        val ram = "%.1f".format(ramMb / 1024f)
        return t(
            "评级 $tier · ${ram}GB 内存 · $cores 核。建议使用${if (glass) "液态玻璃" else "Material You"}。",
            "Rated $tier · ${ram}GB RAM · $cores cores. Recommended: ${if (glass) "Liquid Glass" else "Material You"}."
        )
    }
    val guideDockTitle get() = t("Dock 是可以拖的", "The Dock drags")
    val guideDockBody get() = t(
        "按住底部这条玻璃左右滑，选中块会跟着手指走，并在甩动时横向拉长、纵向压扁——那是玻璃的形变，不是贴图。松手会弹到最近的格。",
        "Drag the glass bar: the selection follows your finger and stretches as you flick. Release and it springs to the nearest tab."
    )
    val guideTipsTitle get() = t("还有两个入口", "Two more things")
    val guideTipsBody get() = t(
        "右下角「写一张明信片」可以挑底色、写字再复制；以后想换版本，去 设置 → 关于 → 检查更新，可以直接装本机上的 APK 或走更新源。",
        "“Write a postcard” picks a frame, takes text and copies it. To update later: Settings → About → Check for updates."
    )

    // ------------------------------------------------------------------ 更新

    val checkUpdate get() = t("检查更新", "Check for updates")
    val updateTitle get() = t("更新", "Update")
    fun updateCurrent(version: String) = t("当前版本 $version", "Installed $version")
    fun updateLatest(version: String) = t("最新版本 $version", "Latest $version")
    val updateNoSource get() = t(
        "还没配置更新源。可以先装本机上已有的 APK，或在下面填一个 update.json 的地址。",
        "No update source configured. Install a local APK, or set an update.json URL below."
    )
    val updatePickLocal get() = t("选择本机 APK", "Pick a local APK")
    val updateInstall get() = t("下载并安装", "Download and install")
    val updateDownloading get() = t("正在下载…", "Downloading…")
    val updateUpToDate get() = t("已经是最新版本", "Already up to date")
    val updateFailed get() = t("连不上更新源，或清单格式不对", "Cannot reach the source, or the manifest is malformed")
    val updateSourceLabel get() = t("更新源（update.json 地址）", "Update source (update.json URL)")
    val updateNotesLabel get() = t("更新内容", "What's new")
    val updateInstallBlocked get() = t(
        "需要允许安装未知来源应用，已跳转到系统开关。",
        "Allow installing unknown apps in system settings; opening it now."
    )
    val updateForceBadge get() = t("强制更新", "Required")
    val updateForceNote get() = t(
        "这个版本必须先安装才能继续使用。",
        "This build must be installed before the app can be used."
    )
    fun updateMinNote(min: Long) = t(
        "低于版本 $min 的安装包需要更新后才能继续。",
        "Builds older than $min must update to continue."
    )
    fun updateSize(mb: String) = t("安装包 $mb MB", "$mb MB download")
    fun updateDownloadingPct(pct: Int) = t("正在下载 $pct%", "Downloading $pct%")
    val updateVerifyFailed get() = t("下载校验没通过，请重试。", "Download failed verification; try again.")
    val updateSourceHint get() = t(
        "支持 owner/repo、GitHub Release 链接，或 update.json 直链",
        "owner/repo, a GitHub release link, or a direct update.json URL"
    )
    fun updateError(code: String) = when (code) {
        "no_source" -> t("还没填更新源", "No update source")
        "not_found" -> t("更新源里没有这个版本（404）", "Version not found (404)")
        "network" -> t("网络不通，或没开「允许明文流量」", "Network failed")
        "parse" -> t("清单解析失败，检查 JSON / Release 格式", "Malformed manifest")
        "no_apk" -> t("清单里没有 APK 下载地址", "No APK link in the manifest")
        else -> t("更新失败", "Update failed")
    }

    val appTitle get() = t("海岸", "Seaside")
    val appKicker get() = t("一段安静的岸线，用动效渲染。", "A quiet coastline, rendered in motion.")

    val modeOverview get() = t("概览", "Overview")
    val modeGallery get() = t("图库", "Gallery")
    val modeSearch get() = t("搜索", "Search")
    val modeSettings get() = t("设置", "Settings")

    val filterAll get() = t("全部海岸", "All shores")
    val filterCalm get() = t("平静", "Calm")
    val filterWild get() = t("汹涌", "Wild")
    val filterGolden get() = t("黄金时刻", "Golden")

    val sectionToday get() = t("今日海岸", "Today's shores")
    val fabPostcard get() = t("写一张明信片", "Write a postcard")

    val searchHint get() = t("搜索海岸、地点…", "Search shores, places…")
    val searchEmpty get() = t("没有找到相关海岸", "No shores found")

    val settings get() = t("设置", "Settings")
    val haptics get() = t("触感反馈", "Haptics")
    val hapticsSub get() = t("每次按下都轻震一下", "A light tap on every press")
    val motion get() = t("动效强度", "Motion")
    val motionSub get() = t("慢一点也很好看", "Slower is fine too")
    val languageLabel get() = t("语言", "Language")
    val languageZh get() = t("中文", "Chinese")
    val languageEn get() = t("English", "English")
    val surfaceLabel get() = t("界面", "Surface")
    val styleGlass get() = t("液态玻璃", "Liquid glass")
    val styleFlat get() = t("Material You", "Material You")
    val appearancePage get() = t("外观", "Appearance")
    val materialYouNote get() = t("颜色跟随系统壁纸自动取色（Android 12 及以上），低版本使用品牌配色。", "Colours follow your wallpaper (Android 12+); older versions use the brand palette.")
    val glassNote get() = t(
        "面板会采样身后的照片：模糊、提色，并在边缘把背景折弯。",
        "Panes sample the photo behind them: blurred, vivid, bent at the edges."
    )

    val glassTitle get() = t("自定义玻璃", "Custom glass")
    val glassBlur get() = t("模糊", "Blur")
    val glassRefraction get() = t("折射", "Refraction")
    val glassSaturation get() = t("提色", "Vibrancy")
    val glassHighlight get() = t("高光", "Highlight")

    val back get() = t("返回", "Back")
    val glassPage get() = t("玻璃", "Glass")
    val hapticPage get() = t("触感与动效", "Haptics & motion")
    val languagePage get() = t("语言", "Language")
    val burnInPage get() = t("防烧屏", "Anti burn-in")
    val aboutPage get() = t("关于", "About")
    val version get() = t("版本", "Version")
    val undo get() = t("撤销", "Undo")
    val favorited get() = t("已收藏", "Saved")
    val unfavorited get() = t("已取消收藏", "Removed")
    val dialogPreview get() = t("弹窗预览", "Dialog preview")
    val dialogPreviewHint get() = t("预览各个弹窗", "Preview each dialog")
    val previewDetail get() = t("详情弹窗", "Detail dialog")
    val previewShare get() = t("分享弹窗", "Share dialog")
    val previewPostcard get() = t("明信片弹窗", "Postcard dialog")
    val hiddenUnlocked get() = t("已解锁隐藏选项", "Hidden option unlocked")
    val aboutData get() = t("数据", "Data")
    val aboutDataValue get() = t("6 张海岸照片 · 全部离线", "6 shores · fully offline")
    val aboutPrivacy get() = t("隐私", "Privacy")
    val aboutPrivacyValue get() = t("无账户 · 无网络请求", "No account · no network")
    val aboutOpenSource get() = t("开源", "Open source")
    val aboutOpenSourceValue get() = t("Kyant0 Backdrop 1.0.0", "Kyant0 Backdrop 1.0.0")
    val aboutMotion get() = t("动效", "Motion")
    val aboutMotionValue get() = t("Apple 液态玻璃跟手", "Apple liquid glass")

    val burnIn get() = t("防烧屏", "Anti burn-in")
    val burnInSub get() = t("周期性切换发光像素，防止 OLED 烧屏", "Periodically shifts lit pixels to prevent OLED burn-in")
    val burnInInterval get() = t("切换间隔", "Switch interval")
    val burnInModeLabel get() = t("护屏方式", "Pixel care")
    val burnInModeChecker get() = t("棋盘", "Checker")
    val burnInModeDrift get() = t("柔雾", "Haze")
    val burnInModeNote get() = t(
        "棋盘：一半像素轮流休息，护屏最强，但整屏会暗一档。柔雾：只压一点亮度、每几分钟整层微移 2px，看不出图案。",
        "Checker: half the pixels rest in turns — strongest, but dims the screen. Haze: a faint veil plus a 2px shift — no visible pattern."
    )
    val minute get() = t("分钟", "min")

    val about get() = t("关于", "About")
    val aboutBody get() = t(
        "六张海岸照片，没有后端，没有账户。玻璃是实时的：它读到什么，就显示什么。",
        "Six shores, no backend, no account. The glass is live: it shows what it reads."
    )
    val credit get() = t("玻璃效果：Kyant0 Backdrop", "Glass: Kyant0 Backdrop")
    val done get() = t("完成", "Done")

    val share get() = t("分享", "Share")
    val save get() = t("保存", "Save")
    val saved get() = t("已保存", "Saved")
    val shareTo get() = t("分享到", "Share to")
    val shareCopy get() = t("复制链接", "Copy link")
    val shareFriend get() = t("发给朋友", "Send to a friend")
    val shareImage get() = t("保存这张照片", "Save this photo")
    val copied get() = t("链接已复制", "Link copied")
    val sentTo get() = t("已发送", "Sent")
    val savedToAlbum get() = t("已存到相册", "Saved to album")

    val postcard get() = t("明信片", "Postcard")
    val postcardHint get() = t("写点什么…", "Write something…")
    val postcardCopy get() = t("复制文字", "Copy text")
    val pickColour get() = t("选一个颜色", "Pick a colour")

    val temp get() = t("气温", "Temp")
    val wind get() = t("风速", "Wind")
    val tide get() = t("潮汐", "Tide")
}

val LocalStrings = compositionLocalOf { Strings(AppLanguage.ZH) }
