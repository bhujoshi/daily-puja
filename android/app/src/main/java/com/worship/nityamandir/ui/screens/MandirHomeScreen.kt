package com.worship.nityamandir.ui.screens

import android.content.Context
import com.worship.nityamandir.BuildConfig
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.worship.nityamandir.engine.*
import com.worship.nityamandir.ui.components.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun MandirHomeScreen(modifier:Modifier=Modifier) {
    val context=LocalContext.current
    val prefs=remember {context.getSharedPreferences("worship",Context.MODE_PRIVATE)}
    val analytics=remember {com.worship.nityamandir.data.MandirAnalytics.from(context)}
    var hindi by remember {mutableStateOf(prefs.getBoolean("hindi",true))}
    // Earlier versions save `last` on the first temple visit, even if the language
    // was never changed. Preserve that experience for existing installations.
    var needsLanguageSelection by remember {
        mutableStateOf(!prefs.contains("hindi") && !prefs.contains("last"))
    }
    if(needsLanguageSelection) {
        LanguageSelectionScreen(onSelectLanguage={selectedHindi ->
            prefs.edit().putBoolean("hindi",selectedHindi).apply()
            hindi=selectedHindi
            analytics.logLanguageChanged(selectedHindi)
            needsLanguageSelection=false
        },modifier=modifier)
        return
    }
    val account=remember {com.worship.nityamandir.data.DevotionAccount(context.applicationContext)}
    val mindfulnessTracker=remember {com.worship.nityamandir.data.MindfulnessTracker(context.applicationContext)}
    val scope=rememberCoroutineScope()
    var reminderEnabled by remember {mutableStateOf(com.worship.nityamandir.data.DailyPujaReminder.isEnabled(prefs))}
    var notificationPermitted by remember {mutableStateOf(com.worship.nityamandir.data.DailyPujaReminder.hasNotificationPermission(context))}
    val notificationPermissionLauncher=androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationPermitted=com.worship.nityamandir.data.DailyPujaReminder.hasNotificationPermission(context)
        analytics.logReminderPermissionResult(granted)
        if(granted && reminderEnabled) {
            com.worship.nityamandir.data.DailyPujaReminder.syncSchedule(context)
        } else if(!granted) {
            com.worship.nityamandir.data.DailyPujaReminder.openAppNotificationSettings(context)
        }
    }
    val initialNotificationPermissionLauncher=androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationPermitted=com.worship.nityamandir.data.DailyPujaReminder.hasNotificationPermission(context)
        analytics.logReminderPermissionResult(granted)
        if(granted && reminderEnabled) {
            com.worship.nityamandir.data.DailyPujaReminder.syncSchedule(context)
        }
    }
    LaunchedEffect(hindi,reminderEnabled) {
        com.worship.nityamandir.data.DailyPujaReminder.syncSchedule(context)
    }
    LaunchedEffect(Unit) {
        if(!context.packageName.endsWith(".verification") &&
            reminderEnabled &&
            com.worship.nityamandir.data.DailyPujaReminder.needsRuntimePermissionRequest(context) &&
            !com.worship.nityamandir.data.DailyPujaReminder.wasPermissionPrompted(prefs)
        ) {
            delay(1200)
            com.worship.nityamandir.data.DailyPujaReminder.markPermissionPrompted(prefs)
            initialNotificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    var mindfulnessScreen by remember {mutableStateOf(false)}
    var devotionSheet by remember {mutableStateOf(false)}
    var devotionPage by remember {mutableStateOf(DevotionPage.PROFILE)}
    LaunchedEffect(Unit) {
        if(account.readReferral() && !account.signedIn) { devotionPage=DevotionPage.LOGIN;devotionSheet=true }
    }
    var customizer by remember {mutableStateOf(false)}
    var customizerDraft by remember {mutableStateOf<com.worship.nityamandir.data.ShrineSelection?>(null)}
    var selection by remember {mutableStateOf(account.selection())}
    val audio=remember {RitualAudio(context)}
    val bhajan=remember {BhajanPlayer(context.applicationContext)}
    var musicSheet by remember {mutableStateOf(false)}
    LaunchedEffect(selection["idols"]) { bhajan.changeIdol(selection["idols"]) }
    DisposableEffect(bhajan) {onDispose {bhajan.release()}}
    DisposableEffect(Unit) {onDispose {audio.release()}}
    val lifecycle=androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    var foreground by remember {mutableStateOf(lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))}
    DisposableEffect(lifecycle) {
        val observer=androidx.lifecycle.LifecycleEventObserver { _,event ->
            if(event==androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                foreground=false
                audio.stop()
                analytics.logAppLifecycle("background")
            }
            if(event==androidx.lifecycle.Lifecycle.Event.ON_START) {
                foreground=true
                analytics.logAppLifecycle("foreground")
            }
            if(event==androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                (context as? android.app.Activity)?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                notificationPermitted=com.worship.nityamandir.data.DailyPujaReminder.hasNotificationPermission(context)
                if(reminderEnabled) com.worship.nityamandir.data.DailyPujaReminder.syncSchedule(context)
            }
        }
        lifecycle.addObserver(observer)
        onDispose {lifecycle.removeObserver(observer)}
    }
    LaunchedEffect(foreground) {
        if(foreground) try { account.sync() } catch(_:Exception) { /* Retain pending completion for retry. */ }
    }
    var menu by remember {mutableStateOf(false)}
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    var session by remember {
        val savedFlowers = OfferedFlowerStorage.decode(
            prefs.getString(OfferedFlowerStorage.PREFS_KEY, null),
            selection.deityCount
        )
        mutableStateOf(WorshipSession(deityCount = selection.deityCount, offeredFlowers = savedFlowers))
    }
    var last by remember {mutableLongStateOf(prefs.getLong("last",System.currentTimeMillis()))}
    var clean by remember {mutableLongStateOf(prefs.getLong("clean",last))}
    var timeOffset by remember {mutableLongStateOf(if(BuildConfig.DEBUG) prefs.getLong("agingOffset",0L) else 0L)}
    var now by remember {mutableLongStateOf(System.currentTimeMillis()+timeOffset)}
    var occasionOverride by remember {mutableStateOf(if(BuildConfig.DEBUG) prefs.getString("occasionOverride",null) else null)}
    var autoDailyTemple by remember {mutableStateOf(prefs.getBoolean(DailyTempleSync.KEY_AUTO_ENABLED,true))}
    val currentLocalDate=remember(now) {
        java.time.Instant.ofEpochMilli(now).atZone(java.time.ZoneId.of("Asia/Kolkata")).toLocalDate()
    }
    val todayTemple=remember(currentLocalDate) {
        DailyTemples.forDate(currentLocalDate)
    }
    val accountScope=DailyTempleSync.scopeKey(account.profile?.optString("id"),account.signedIn)
    val activeOccasion=remember(currentLocalDate,occasionOverride) {
        TempleOccasions.activeOccasion(currentLocalDate,occasionOverride)
    }
    val currentSceneOccasion=remember(selection,activeOccasion) {
        TempleOccasions.forSelection(selection,activeOccasion)
    }
    LaunchedEffect(account.profile) {
        val todayStr=currentLocalDate.toString()
        val lastApplied=prefs.getString(DailyTempleSync.lastAppliedPreferenceKey(accountScope),null)
        val manualOverride=prefs.getString(DailyTempleSync.manualOverridePreferenceKey(accountScope),null)
        if(!DailyTempleSync.shouldAutoApply(autoDailyTemple,todayStr,lastApplied,manualOverride)) {
            val next=account.selection()
            if(next!=selection) {
                selection=next
                if(session.deityCount!=next.deityCount) session=WorshipSession(deityCount=next.deityCount)
            }
        }
    }
    LaunchedEffect(currentLocalDate,autoDailyTemple,accountScope) {
        val todayStr=currentLocalDate.toString()
        val lastKey=DailyTempleSync.lastAppliedPreferenceKey(accountScope)
        val overrideKey=DailyTempleSync.manualOverridePreferenceKey(accountScope)
        if(DailyTempleSync.shouldAutoApply(autoDailyTemple,todayStr,prefs.getString(lastKey,null),prefs.getString(overrideKey,null))) {
            prefs.edit().putString(lastKey,todayStr).apply()
            val next=todayTemple.presetSelection
            if(next!=selection) {
                selection=next
                if(session.deityCount!=next.deityCount) session=WorshipSession(deityCount=next.deityCount)
            }
            analytics.logDailyTempleApplied(todayTemple.id,"auto")
            try { account.saveSelection(next) } catch(_:Exception) { }
        }
    }
    LaunchedEffect(activeOccasion?.id,account.profile) {
        val occasion=activeOccasion ?: return@LaunchedEffect
        val autoKey="auto_occasion_${occasion.id}_${currentLocalDate.year}"
        if(!autoDailyTemple && !prefs.getBoolean(autoKey,false) && account.selection().original) {
            prefs.edit().putBoolean(autoKey,true).apply()
            selection=occasion.presetSelection
            if(session.deityCount!=occasion.presetSelection.deityCount) session=WorshipSession(deityCount=occasion.presetSelection.deityCount)
            try { account.saveSelection(occasion.presetSelection) } catch(_:Exception) { }
        }
    }
    LaunchedEffect(Unit) {prefs.edit().putLong("last",last).putLong("clean",clean).apply()}
    var wipe by remember {mutableFloatStateOf(0f)}
    val cleanedAreas=remember(selection) {mutableStateListOf<TemplePoint>()}
    val shrineSpace=remember(selection) {ShrineSpace.forId(selection["shrine"])}
    var cleaningSweep by remember {mutableStateOf(false)}
    val plateOfferingsReveal=remember {Animatable(1f)}
    var pendingPlateReveal by remember {mutableStateOf(false)}
    fun finishCleaning(method:String) {
        clean=System.currentTimeMillis()+timeOffset;now=clean
        prefs.edit()
            .putLong("clean",clean)
            .remove(OfferedFlowerStorage.PREFS_KEY)
            .apply()
        session=WorshipSession(deityCount=selection.deityCount)
        wipe=0f;cleanedAreas.clear();cleaningSweep=false
        pendingPlateReveal=true
        analytics.logTempleCleaned(method)
    }
    LaunchedEffect(pendingPlateReveal) {
        if(pendingPlateReveal) {
            plateOfferingsReveal.snapTo(0f)
            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
            plateOfferingsReveal.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
            pendingPlateReveal=false
        }
    }
    LaunchedEffect(cleaningSweep) {
        if(cleaningSweep) {
            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            // Realistic serpentine sweeping order across shrine rows and foreground
            val allSamples=ShrineCleaning.samples(shrineSpace)
            val rows=allSamples.take(64).chunked(8).flatMapIndexed { rowIdx, row ->
                if(rowIdx%2==0) row else row.reversed()
            }
            val ordered=rows+allSamples.drop(64)
            ordered.forEach {point ->
                cleanedAreas.add(point);wipe=ShrineCleaning.coverage(shrineSpace,cleanedAreas)
                delay(16)
            }
            finishCleaning("tap")
        }
    }
    var bathTarget by remember {mutableStateOf<Int?>(null)}
    val flowerFlights=remember {mutableStateListOf<FlowerFlight>()}
    var nextFlowerId by remember {mutableLongStateOf(0L)}
    var prasadRunning by remember {mutableStateOf(false)}
    val prasad=remember {Animatable(0f)}
    var aartiRunning by remember {mutableStateOf(false)}
    var bellRunning by remember {mutableStateOf(false)}
    var conchRunning by remember {mutableStateOf(false)}
    val bell=remember {Animatable(0f)}
    val conch=remember {Animatable(0f)}
    val bath=remember {Animatable(0f)}
    val aarti=remember {Animatable(0f)}
    val aartiMotion=aarti.value
    LaunchedEffect(timeOffset,foreground) {
        if(!foreground) return@LaunchedEffect
        while(isActive) {now=System.currentTimeMillis()+timeOffset;delay(30000)}
    }
    val aging=AgingEngine.calculateAging(last,clean,now)
    val needsCleaning=aging.needsCleaning && session.offeredFlowers.isNotEmpty()
    var lastAartiDate by remember {mutableStateOf(prefs.getString(DailyDiyaState.KEY_LAST_AARTI_DATE,null))}
    var lastCoinAnimatedDate by remember {mutableStateOf(prefs.getString(DailyDiyaState.KEY_LAST_COIN_ANIM_DATE,null))}
    var menuHighlightDate by remember {mutableStateOf(prefs.getString(DailyDiyaState.KEY_MENU_HIGHLIGHT_DATE,null))}
    var coinCollectionRunId by remember {mutableIntStateOf(0)}
    var coinCollectionActive by remember {mutableStateOf(false)}
    var coinHasArrived by remember {mutableStateOf(false)}
    var menuImpactPulse by remember {mutableFloatStateOf(0f)}
    var profileCoinHighlight by remember {mutableStateOf(false)}
    var rootTopLeft by remember {mutableStateOf(Offset.Zero)}
    var rootSize by remember {mutableStateOf(IntSize.Zero)}
    var menuButtonCenterInRoot by remember {mutableStateOf(Offset.Unspecified)}
    val mainDiyaLitToday=DailyDiyaState.isMainDiyaLitForDay(lastAartiDate,currentLocalDate,needsCleaning)
    val menuHighlightPending=DailyDiyaState.isMenuHighlightPending(menuHighlightDate,currentLocalDate,needsCleaning)
    val menuHighlighted=menuHighlightPending && (!coinCollectionActive || coinHasArrived)
    val ritualBusy=bathTarget!=null || aartiRunning || bellRunning || conchRunning || prasadRunning
    val busy=ritualBusy || flowerFlights.isNotEmpty()
    LaunchedEffect(needsCleaning) {
        if(needsCleaning) {
            coinCollectionActive=false
            coinHasArrived=false
            menuImpactPulse=0f
        }
    }
    LaunchedEffect(menu) {
        if(!menu) profileCoinHighlight=false
    }
    LaunchedEffect(selection) {
        bathTarget=null;flowerFlights.clear();aartiRunning=false;bellRunning=false;conchRunning=false;prasadRunning=false
        coinCollectionActive=false;menuImpactPulse=0f
        audio.stop()
        val savedFlowers = OfferedFlowerStorage.decode(
            prefs.getString(OfferedFlowerStorage.PREFS_KEY, null),
            selection.deityCount
        )
        session=WorshipSession(deityCount=selection.deityCount, offeredFlowers=savedFlowers)
        wipe=0f;cleaningSweep=false
    }
    fun tr(hi:String,en:String)=if(hindi) hi else en
    var bellSource by remember {mutableStateOf("altar")}
    var nextBathDeity by remember(selection.deityCount) {mutableIntStateOf(0)}
    var nextTilakDeity by remember(selection.deityCount) {mutableIntStateOf(0)}
    var nextFlowerDeity by remember(selection.deityCount) {mutableIntStateOf(0)}
    fun ringBell(source:String="altar") {
        if(foreground && !needsCleaning && !bellRunning && !aartiRunning) {
            bellSource=source
            bellRunning=true
        }
    }
    fun soundConch(source:String="altar") {
        if(foreground && !needsCleaning && !conchRunning && !aartiRunning) {
            analytics.logRitualConchBlown(source,session.step)
            conchRunning=true
        }
    }
    fun offerFlowerToDeity(deity:Int, index:Int, source:String="altar") {
        if(needsCleaning || !foreground || aartiRunning) return
        analytics.logRitualFlowerOffered(deity,index,source,session.step)
        val currentCount=session.offeredFlowers.count {it.deity==deity}+flowerFlights.count {it.offering.deity==deity}
        val plateSlots=com.worship.nityamandir.data.FlowerAssets.plateFlowerSlots(selection,TempleSceneLayout.FLOWER_COUNT)
        val flowerPath=plateSlots[Math.floorMod(index,plateSlots.size)]
        val flightOffering=FlowerOffering(index,deity,IdolPlacement(selection).offering(deity,currentCount),flowerPath=flowerPath)
        flowerFlights.add(FlowerFlight(nextFlowerId++,flightOffering))
    }
    fun offerFlower(index:Int, source:String="altar") {
        if(needsCleaning || !foreground || aartiRunning) return
        val covered=session.flowers+flowerFlights.map {it.offering.deity}
        val target=(0 until selection.deityCount).firstOrNull {it !in covered}
            ?: if(selection.deityCount>1) (nextFlowerDeity++)%selection.deityCount else 0
        offerFlowerToDeity(target, index, source)
    }
    fun light(source:String="altar") {
        if(!needsCleaning && !aartiRunning) {
            if(!session.lit) {
                analytics.logRitualDiyaLit(source,session.step)
                session=session.copy(lit=true)
            }
            audio.cue(com.worship.nityamandir.R.raw.flower_offering)
        }
    }
    fun batheDeity(deity:Int?, source:String="altar") {
        if(needsCleaning || !foreground || bathTarget!=null || aartiRunning) return
        val target=deity?.takeIf {it in 0 until selection.deityCount}
            ?: (0 until selection.deityCount).firstOrNull {it !in session.bathed}
            ?: if(selection.deityCount>1) (nextBathDeity++)%selection.deityCount else 0
        analytics.logRitualDeityBathed(target,source,session.step)
        bathTarget=target
    }
    fun applyTilak(deity:Int?=null, source:String="altar") {
        if(needsCleaning || !foreground || aartiRunning) return
        val target=deity?.takeIf {it in 0 until selection.deityCount}
            ?: (0 until selection.deityCount).firstOrNull {it !in session.tilak}
            ?: if(selection.deityCount>1) (nextTilakDeity++)%selection.deityCount else 0
        analytics.logRitualTilakApplied(target,source,session.step)
        session=session.copy(tilak=session.tilak+target)
        audio.cue(com.worship.nityamandir.R.raw.flower_offering)
    }
    fun deityAction(deity:Int, source:String="altar") {
        if(needsCleaning || !foreground || aartiRunning) return
        offerFlowerToDeity(deity,(0 until TempleSceneLayout.FLOWER_COUNT).random(),source)
    }
    fun startAarti(source:String="altar") {
        if(!needsCleaning && !aartiRunning) {
            bellRunning=false
            analytics.logRitualAartiStarted(source,session.step)
            session=session.copy(aartiLit=true)
            aartiRunning=true
        }
    }
    LaunchedEffect(bathTarget) {
        val target=bathTarget ?: return@LaunchedEffect
        audio.cue(com.worship.nityamandir.R.raw.water_offering)
        try {bath.snapTo(0f);bath.animateTo(1f,tween(2900,easing=LinearEasing))}
        finally {audio.stopCue(com.worship.nityamandir.R.raw.water_offering)}
        session=session.copy(bathed=session.bathed+target);bathTarget=null
    }
    flowerFlights.toList().forEach { flight ->
        key(flight.id) {
            LaunchedEffect(Unit) {
                audio.cue(com.worship.nityamandir.R.raw.flower_offering)
                flight.progress.animateTo(1f,tween(1350,easing=LinearEasing))
                val offering=flight.offering
                session=session.offerFlower(offering.flowerIndex,offering.deity,offering.position,offering.rotation,offering.flowerPath)
                prefs.edit().putString(OfferedFlowerStorage.PREFS_KEY, OfferedFlowerStorage.encode(session.offeredFlowers)).apply()
                flowerFlights.remove(flight)
            }
        }
    }
    fun offerPrasad(source:String="altar") {
        if(foreground && !needsCleaning && !prasadRunning && !aartiRunning) {
            analytics.logRitualPrasadOffered(source,session.step)
            session=session.copy(prasadOffered=false)
            prasadRunning=true
        }
    }
    LaunchedEffect(prasadRunning) {
        if(!prasadRunning) return@LaunchedEffect
        audio.cue(com.worship.nityamandir.R.raw.flower_offering)
        prasad.snapTo(0f);prasad.animateTo(1f,tween(4000,easing=LinearEasing))
        session=session.copy(prasadOffered=true);prasadRunning=false
    }
    LaunchedEffect(aartiRunning,foreground) {
        if(!aartiRunning) return@LaunchedEffect
        if(!foreground) {aartiRunning=false;return@LaunchedEffect}
        try {
            audio.cue(com.worship.nityamandir.R.raw.bell,loop=true)
            aarti.snapTo(0f);aarti.animateTo(1f,tween(21000,easing=LinearEasing))
            last=System.currentTimeMillis()+timeOffset;clean=last;now=last
            val completedDate=DailyDiyaState.isoDate(now)
            val shouldCollectCoin=DailyDiyaState.shouldTriggerCoinCollection(completedDate,lastCoinAnimatedDate)
            lastAartiDate=completedDate
            val editor=prefs.edit()
                .putLong("last",last)
                .putLong("clean",clean)
                .putString(DailyDiyaState.KEY_LAST_AARTI_DATE,completedDate)
            if(shouldCollectCoin) {
                lastCoinAnimatedDate=completedDate
                menuHighlightDate=completedDate
                editor.putString(DailyDiyaState.KEY_LAST_COIN_ANIM_DATE,completedDate)
                editor.putString(DailyDiyaState.KEY_MENU_HIGHLIGHT_DATE,completedDate)
                coinHasArrived=false
                menuImpactPulse=0f
                coinCollectionRunId++
                coinCollectionActive=true
            }
            editor.apply()
            session=session.copy(aartiComplete=true,complete=true);aartiRunning=false
            bhajan.startAarti()
        } finally {audio.stopCue(com.worship.nityamandir.R.raw.bell)}
    }
    LaunchedEffect(bellRunning,foreground) {
        if(!bellRunning) return@LaunchedEffect
        if(!foreground) {bellRunning=false;return@LaunchedEffect}
        try {
            audio.cue(com.worship.nityamandir.R.raw.bell)
            bell.snapTo(0f);bell.animateTo(1f,tween(3500,easing=LinearEasing))
            session=session.copy(bellRung=true)
            bellRunning=false
            analytics.logBellRung(bellSource)
        } finally { if(!aartiRunning) audio.stopCue(com.worship.nityamandir.R.raw.bell) }
    }
    LaunchedEffect(conchRunning,foreground) {
        if(!conchRunning) return@LaunchedEffect
        if(!foreground) {conchRunning=false;return@LaunchedEffect}
        try {
            audio.cue(com.worship.nityamandir.R.raw.conch)
            conch.snapTo(0f);conch.animateTo(1f,tween(13500,easing=LinearEasing))
            session=session.copy(conchBlown=true)
            conchRunning=false
        } finally {audio.stopCue(com.worship.nityamandir.R.raw.conch)}
    }
    LaunchedEffect(session.aartiComplete) {
        if(session.aartiComplete) {
            account.recordCompletion()
            com.worship.nityamandir.data.DailyPujaReminder.recordPujaCompletedToday(context)
            com.worship.nityamandir.data.PlayStoreReviewHelper.recordPujaCompleted(prefs)
            analytics.logPujaCompleted(
                deityCount=selection.deityCount,
                shrineId=selection["shrine"],
                idolsId=selection["idols"],
                streakDays=account.streakDays,
                signedIn=account.signedIn
            )
            try {account.sync()} catch(_:Exception) { /* Retry explicitly from the account screen. */ }
        }
    }
    LaunchedEffect(Unit) {
        analytics.logTempleEntered(needsCleaning,selection.deityCount,selection["shrine"],selection["idols"])
        bhajan.preload()
    }
    LaunchedEffect(hindi,account.signedIn,selection["idols"]) {
        analytics.syncUserContext(hindi,account.signedIn,selection["idols"])
    }
    val homeScreenPair=when {
        customizer || mindfulnessScreen || musicSheet || devotionSheet -> null
        menu -> "navigation_drawer" to "MandirNavigationDrawer"
        needsCleaning -> "mandir_cleaning" to "MandirHomeScreen"
        session.aartiComplete -> "mandir_puja_complete" to "MandirHomeScreen"
        else -> "mandir_sanctum" to "MandirHomeScreen"
    }
    LaunchedEffect(homeScreenPair) {
        homeScreenPair?.let {(screenName,screenClass) ->
            analytics.logScreenView(screenName,screenClass)
        }
    }
    val cream=Color(0xFFFAF6EE)
    fun startTapCleaning() {
        if(needsCleaning && !cleaningSweep) {
            analytics.logTempleCleaningStarted("tap")
            cleaningSweep=true
        }
    }
    Box(
        modifier
            .fillMaxSize()
            .background(com.worship.nityamandir.ui.theme.DarkSanctumBackground)
            .onGloballyPositioned { coords ->
                rootTopLeft = coords.positionInRoot()
                rootSize = coords.size
            }
    ) {
        if (!mindfulnessScreen) Box(Modifier.fillMaxSize()) {
            if(!customizer) key(selection) { MandirAltarView(session,if(needsCleaning) aging.flowerWitherFactor else 0f,
                bathTarget,bath.value,flowerFlights.toList(),aartiRunning,aartiMotion,
                onDeityClick={deityAction(it,"altar")},onDiyaClick={light("altar")},onBellClick={ringBell("altar")},
                prasadRunning=prasadRunning,prasadProgress=prasad.value,
                cleanedAreas=cleanedAreas.toList(),
                bellRunning=bellRunning || aartiRunning,bellProgress=if(aartiRunning) aartiMotion else bell.value,conchRunning=conchRunning,conchProgress=conch.value,
                onFlowerClick={offerFlower(it,"altar")},onConchClick={soundConch("altar")},onAartiClick={startAarti("altar")},onPrasadClick={offerPrasad("altar")},
                onWaterClick={batheDeity(it,"altar")},onTilakClick={applyTilak(null,"altar")},selection=selection,
                showModels=true,activeOccasion=activeOccasion,
                interactionsEnabled=!needsCleaning,
                mainDiyaAlwaysLit=mainDiyaLitToday,
                showPlateOfferings=!needsCleaning,
                plateOfferingsReveal=plateOfferingsReveal.value,
                cleaningProgress=wipe) }
            if(needsCleaning) Box(
                Modifier
                    .matchParentSize()
                    .pointerInput(timeOffset,selection,cleaningSweep) {
                        detectTapGestures { startTapCleaning() }
                    }
                    .pointerInput(timeOffset,selection,cleaningSweep) {
                        detectDragGestures {change,_ ->
                            change.consume()
                            if(!cleaningSweep) {
                                val viewport=TempleViewport(size.width.toFloat(),size.height.toFloat())
                                val point=viewport.point(change.position.x,change.position.y)
                                if(ShrineCleaning.contains(shrineSpace,point) && cleanedAreas.none {kotlin.math.hypot(it.x-point.x,it.y-point.y)<.018f}) {
                                    if(cleanedAreas.isEmpty()) analytics.logTempleCleaningStarted("swipe")
                                    cleanedAreas.add(point);wipe=ShrineCleaning.coverage(shrineSpace,cleanedAreas)
                                    if(wipe>=.9f) {finishCleaning("swipe")}
                                }
                            }
                        }
                    }
            )
        }
        // Top options bar leaves the entire altar and thali free of text before, during, and after aarti.
        val showSanctumTopBar=!menu && !musicSheet && !devotionSheet && !customizer && !mindfulnessScreen
        if(showSanctumTopBar) {
            val hasMusic=bhajan.current!=null || bhajan.loading
            Row(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
                    .padding(horizontal=14.dp,vertical=8.dp),
                horizontalArrangement=if(hasMusic) Arrangement.spacedBy(8.dp) else Arrangement.End,
                verticalAlignment=Alignment.Top
            ) {
                if(hasMusic) {
                    BhajanMiniPlayer(
                        bhajan,
                        hindi,
                        {analytics.logBhajanControlAction("expand","${bhajan.current?.id.orEmpty()}","mini_player");musicSheet=true},
                        Modifier.weight(1f),
                        showTrackNavigation=false,
                        compact=true
                    )
                }
                SacredMenuButton(
                    onClick={
                        val wasHighlighted=menuHighlightPending || coinCollectionActive
                        coinCollectionActive=false
                        coinHasArrived=false
                        menuImpactPulse=0f
                        if(wasHighlighted) {
                            menuHighlightDate=null
                            prefs.edit().remove(DailyDiyaState.KEY_MENU_HIGHLIGHT_DATE).apply()
                            profileCoinHighlight=true
                        }
                        menu=true
                    },
                    contentDescription=tr("मंदिर विकल्प","Temple options"),
                    highlighted=menuHighlighted,
                    impactPulse=menuImpactPulse,
                    animateHighlight=foreground,
                    highlightStateDescription=tr("नया पुण्य सिक्का प्राप्त हुआ","New punya coin collected"),
                    modifier=Modifier.onGloballyPositioned { coords ->
                        menuButtonCenterInRoot=coords.boundsInRoot().center
                    }
                )
            }
        }
        if(coinCollectionActive && showSanctumTopBar && rootSize.width>0 && rootSize.height>0) {
            val coinViewport=remember(rootSize) {
                TempleViewport(rootSize.width.toFloat(),rootSize.height.toFloat())
            }
            val coinIdolPlacement=remember(selection) {IdolPlacement(selection)}
            val coinOrigin=remember(coinViewport,coinIdolPlacement) {
                val anchor=TemplePoint(
                    x=0.50f,
                    y=(coinIdolPlacement.top + coinIdolPlacement.height * 0.70f).coerceIn(0.48f,0.66f)
                )
                coinViewport.pixel(anchor).let {Offset(it.x,it.y)}
            }
            val density=LocalDensity.current
            val coinTarget=if(menuButtonCenterInRoot!=Offset.Unspecified) {
                menuButtonCenterInRoot - rootTopLeft
            } else {
                with(density) {Offset(rootSize.width - 38.dp.toPx(),56.dp.toPx())}
            }
            CoinCollectionOverlay(
                runId=coinCollectionRunId,
                origin=coinOrigin,
                target=coinTarget,
                visible=true,
                onFirstCoinArrived={coinHasArrived=true},
                onImpactPulse={menuImpactPulse=it},
                onFinished={
                    coinCollectionActive=false
                    menuImpactPulse=0f
                }
            )
        }
        if(mindfulnessScreen) ShrineControlsTheme {
            MindfulnessMeditationScreen(
                hindi=hindi,
                stats=mindfulnessTracker.stats,
                onSessionStarted={practice,mins,subOption ->
                    analytics.logMindfulnessStarted(practice.id,mins,subOption)
                },
                onSessionCompleted={practice,mins,completedEarly,japaCount ->
                    val updated=mindfulnessTracker.recordSession(mins,practice)
                    account.recordCompletion()
                    com.worship.nityamandir.data.DailyPujaReminder.recordPujaCompletedToday(context)
                    analytics.logMindfulnessCompleted(
                        practice=practice.id,
                        durationMinutes=mins,
                        streakDays=updated.streakDays,
                        totalSessions=updated.totalSessions,
                        completedEarly=completedEarly,
                        japaCount=japaCount
                    )
                    scope.launch {
                        try { account.sync() } catch(_:Exception) { /* Retain pending completion for retry. */ }
                    }
                },
                onClose={mindfulnessScreen=false}
            )
        }
        if(customizer) ShrineControlsTheme { ShrineCustomizer(account,customizerDraft ?: selection,hindi,
            onDismiss={customizer=false;customizerDraft=null},onAccount={customizerDraft=it;customizer=false;devotionPage=if(account.signedIn) DevotionPage.PACKAGE else DevotionPage.LOGIN;devotionSheet=true},
            onApplied={applied ->
                val todayStr=currentLocalDate.toString()
                val lastKey=DailyTempleSync.lastAppliedPreferenceKey(accountScope)
                val overrideKey=DailyTempleSync.manualOverridePreferenceKey(accountScope)
                if(todayTemple.matchesSelection(applied)) {
                    prefs.edit().remove(overrideKey).putString(lastKey,todayStr).apply()
                } else {
                    prefs.edit().putString(overrideKey,todayStr).putString(lastKey,todayStr).apply()
                }
                selection=applied;customizerDraft=null;session=WorshipSession(deityCount=applied.deityCount);customizer=false
            },
            player=bhajan,onMusic={customizerDraft=it;customizer=false;musicSheet=true},activeOccasion=activeOccasion,todayTemple=todayTemple) }
        if(devotionSheet) ShrineControlsTheme { DevotionSheet(account,hindi,{devotionSheet=false},onCustomize={devotionSheet=false;customizerDraft=null;customizer=true},canCustomize=!busy,page=devotionPage,
            player=bhajan,onMusic={devotionSheet=false;musicSheet=true},
            onSignedIn={if(customizerDraft!=null) {devotionSheet=false;customizer=true}}) }
        if(musicSheet) BhajanPlayerSheet(bhajan,hindi,{musicSheet=false;if(customizerDraft!=null) customizer=true})
        ShrineControlsTheme {
            MandirNavigationDrawer(menu,{menu=false;profileCoinHighlight=false},hindi) {
                if(bhajan.current != null || bhajan.loading) {
                    BhajanMiniPlayer(bhajan,hindi,{analytics.logDrawerItemSelected("mini_player");menu=false;profileCoinHighlight=false;musicSheet=true})
                    Spacer(Modifier.height(4.dp))
                }
                // Profile & Devotion Coins Card
                SacredDrawerCard(
                    title=tr("मेरी प्रोफ़ाइल","My profile"),
                    subtitle=if(account.signedIn) tr("भक्ति खाता जुड़ा है","Devotion account active") else tr("प्रगति और सिक्के सहेजें","Save progress & coins"),
                    leadingIcon={Icon(Icons.Outlined.AccountCircle,null,tint=if(profileCoinHighlight) Color(0xFFD85816) else RitualGold,modifier=Modifier.size(24.dp))},
                    featured=profileCoinHighlight,
                    trailingContent={
                        Surface(
                            shape=RoundedCornerShape(50),
                            color=if(profileCoinHighlight) Color(0xFFFCE3A4) else Color(0xFFF3E2C3),
                            border=BorderStroke(if(profileCoinHighlight) 1.5.dp else 1.dp,if(profileCoinHighlight) Color(0xFFD85816) else Color(0x66B3833B))
                        ) {
                            Row(
                                Modifier.padding(horizontal=10.dp,vertical=4.dp),
                                verticalAlignment=Alignment.CenterVertically,
                                horizontalArrangement=Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.Toll,null,tint=if(profileCoinHighlight) Color(0xFFD85816) else RitualGold,modifier=Modifier.size(15.dp))
                                Text("${account.coins}",fontSize=13.sp,fontWeight=androidx.compose.ui.text.font.FontWeight.Bold,color=RitualInk)
                            }
                        }
                    },
                    onClick={analytics.logDrawerItemSelected("profile");menu=false;profileCoinHighlight=false;devotionPage=DevotionPage.PROFILE;devotionSheet=true}
                )

                // Featured Customization Card: Mandir Sajaye
                SacredDrawerCard(
                    title=tr("मंदिर सजाएँ","Mandir Sajaye"),
                    subtitle=tr("मूर्तियाँ, फूल और दीपक बदलें","Customize idols, flowers & lamps"),
                    leadingIcon={Icon(Icons.Outlined.AutoAwesome,null,tint=Color(0xFF9C6514),modifier=Modifier.size(22.dp))},
                    featured=true,
                    enabled=!busy,
                    onClick={analytics.logDrawerItemSelected("mandir_sajaye");menu=false;customizerDraft=null;customizer=true}
                )

                if(activeOccasion!=null) {
                    val isOccasionActive=activeOccasion.matchesSelection(selection)
                    SacredDrawerCard(
                        title="🪔 ${activeOccasion.title(hindi)}",
                        subtitle=if(isOccasionActive) tr("उत्सव मंदिर सक्रिय है · ${activeOccasion.subtitleHi}","Festival setting active · ${activeOccasion.subtitleEn}")
                            else activeOccasion.subtitle(hindi),
                        leadingIcon={Icon(Icons.Outlined.AutoAwesome,null,tint=Color(0xFFA82424),modifier=Modifier.size(22.dp))},
                        featured=!isOccasionActive,
                        enabled=!busy,
                        onClick={
                            menu=false
                            val next=activeOccasion.presetSelection
                            val todayStr=currentLocalDate.toString()
                            if(!todayTemple.matchesSelection(next)) {
                                prefs.edit()
                                    .putString(DailyTempleSync.manualOverridePreferenceKey(accountScope),todayStr)
                                    .putString(DailyTempleSync.lastAppliedPreferenceKey(accountScope),todayStr)
                                    .apply()
                            }
                            selection=next
                            session=WorshipSession(deityCount=next.deityCount)
                            scope.launch { try { account.saveSelection(next) } catch(_:Exception) { } }
                        }
                    )
                }

                // Mindfulness & Meditation Screen: Dhyan Sadhana
                SacredDrawerCard(
                    title=tr("ध्यान","Mindfulness"),
                    subtitle=tr("साँस, दीपक की लौ या मंत्र पर ध्यान दें","Breathing, flame gazing or mantra"),
                    leadingIcon={Icon(Icons.Outlined.SelfImprovement,null,tint=RitualGold,modifier=Modifier.size(22.dp))},
                    trailingContent=mindfulnessTracker.stats.totalMinutes.takeIf {it>0}?.let {mins ->
                        {
                            Surface(
                                shape=RoundedCornerShape(50),
                                color=Color(0xFFF3E2C3),
                                border=BorderStroke(1.dp,Color(0x66B3833B))
                            ) {
                                Text(
                                    if(hindi) "$mins मि." else "${mins}m",
                                    Modifier.padding(horizontal=9.dp,vertical=4.dp),
                                    fontSize=12.sp,
                                    fontWeight=FontWeight.Bold,
                                    color=RitualInk
                                )
                            }
                        }
                    },
                    enabled=!busy,
                    modifier=Modifier.testTag("drawer-mindfulness"),
                    onClick={analytics.logDrawerItemSelected("mindfulness");menu=false;mindfulnessScreen=true}
                )

                // Music Player Card
                SacredDrawerCard(
                    title=tr("संगीत प्लेयर खोलें","Open music player"),
                    subtitle=tr("भजन और आरती सुनें","Listen to bhajans & aarti"),
                    leadingIcon={Icon(Icons.Outlined.MusicNote,null,tint=RitualGold,modifier=Modifier.size(22.dp))},
                    onClick={analytics.logDrawerItemSelected("music_player");menu=false;musicSheet=true}
                )

                // WhatsApp Share Card
                SacredDrawerCard(
                    title=tr("WhatsApp पर साझा करें","Share on WhatsApp"),
                    subtitle=tr("परिवार और मित्रों को आमंत्रित करें","Invite family & friends"),
                    leadingIcon={WhatsAppIcon()},
                    onClick={analytics.logDrawerItemSelected("whatsapp_share");menu=false;devotionPage=DevotionPage.SHARE;devotionSheet=true}
                )

                // Play Store 5-Star Rating Card
                SacredDrawerCard(
                    title=tr("Play Store पर ५-स्टार दें","Rate 5★ on Play Store"),
                    subtitle=tr("पवित्र मंदिर के प्रसार में सहयोग करें","Support Pavitra Mandir with a review"),
                    leadingIcon={Icon(Icons.Outlined.StarOutline,null,tint=RitualGold,modifier=Modifier.size(22.dp))},
                    onClick={
                        analytics.logDrawerItemSelected("rate_play_store")
                        menu=false
                        com.worship.nityamandir.data.PlayStoreReviewHelper.openPlayStoreListing(context,prefs)
                    }
                )

                // Morning 8:00 AM Daily Puja Reminder Toggle Card
                val reminderActive=reminderEnabled && notificationPermitted
                SacredDrawerCard(
                    title=tr("प्रातः ८:०० पूजा स्मरण","8:00 AM Puja Reminder"),
                    subtitle=when {
                        !reminderEnabled -> tr("प्रतिदिन सुबह पूजा याद दिलाने हेतु चालू करें","Turn on daily morning puja notification")
                        !notificationPermitted -> tr("सूचना अनुमति दें · प्रतिदिन सुबह ८:०० बजे","Allow notifications · Daily at 8:00 AM")
                        else -> tr("प्रतिदिन सुबह ८:०० बजे सक्रिय","Active daily at 8:00 AM")
                    },
                    leadingIcon={
                        Icon(
                            if(reminderActive) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsNone,
                            null,
                            tint=RitualGold,
                            modifier=Modifier.size(22.dp)
                        )
                    },
                    trailingContent={
                        Surface(
                            shape=RoundedCornerShape(50),
                            color=when {
                                reminderActive -> RitualInk
                                reminderEnabled -> Color(0xFFFCECD2)
                                else -> Color(0xFFEDE0CE)
                            },
                            border=BorderStroke(1.dp,if(reminderActive) RitualInk else Color(0x66B3833B))
                        ) {
                            Text(
                                text=when {
                                    reminderActive -> tr("चालू","ON")
                                    reminderEnabled -> tr("अनुमति","Allow")
                                    else -> tr("बंद","OFF")
                                },
                                modifier=Modifier.padding(horizontal=10.dp,vertical=4.dp),
                                fontSize=12.sp,
                                fontWeight=FontWeight.SemiBold,
                                color=if(reminderActive) cream else RitualInk
                            )
                        }
                    },
                    modifier=Modifier.testTag("drawer-morning-reminder"),
                    onClick={
                        analytics.logDrawerItemSelected("morning_reminder")
                        if(reminderEnabled && !notificationPermitted) {
                            if(com.worship.nityamandir.data.DailyPujaReminder.needsRuntimePermissionRequest(context)) {
                                com.worship.nityamandir.data.DailyPujaReminder.markPermissionPrompted(prefs)
                                notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                com.worship.nityamandir.data.DailyPujaReminder.openAppNotificationSettings(context)
                            }
                        } else {
                            val next=!reminderEnabled
                            reminderEnabled=next
                            com.worship.nityamandir.data.DailyPujaReminder.setEnabled(context,next)
                            analytics.logReminderToggled(next,"drawer")
                            if(next && !notificationPermitted) {
                                if(com.worship.nityamandir.data.DailyPujaReminder.needsRuntimePermissionRequest(context)) {
                                    com.worship.nityamandir.data.DailyPujaReminder.markPermissionPrompted(prefs)
                                    notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    com.worship.nityamandir.data.DailyPujaReminder.openAppNotificationSettings(context)
                                }
                            }
                        }
                    }
                )

                // Auto Daily Temple Toggle Card
                SacredDrawerCard(
                    title=tr("प्रतिदिन स्वचालित मंदिर","Auto Daily Temple"),
                    subtitle=if(autoDailyTemple) tr("हर दिन के अनुसार मंदिर व देवता अपने आप बदलें","Switch temple & deity automatically each day")
                        else tr("आपका चुना हुआ मंदिर स्थिर रहेगा","Keep your chosen temple fixed across days"),
                    leadingIcon={Icon(Icons.Outlined.CalendarToday,null,tint=RitualGold,modifier=Modifier.size(22.dp))},
                    trailingContent={
                        Surface(
                            shape=RoundedCornerShape(50),
                            color=if(autoDailyTemple) RitualInk else Color(0xFFEDE0CE),
                            border=BorderStroke(1.dp,if(autoDailyTemple) RitualInk else Color(0x66B3833B))
                        ) {
                            Text(
                                text=if(autoDailyTemple) tr("चालू","ON") else tr("बंद","OFF"),
                                modifier=Modifier.padding(horizontal=10.dp,vertical=4.dp),
                                fontSize=12.sp,
                                fontWeight=FontWeight.SemiBold,
                                color=if(autoDailyTemple) cream else RitualInk
                            )
                        }
                    },
                    modifier=Modifier.testTag("drawer-auto-daily-temple"),
                    onClick={
                        analytics.logDrawerItemSelected("auto_daily_temple")
                        val next=!autoDailyTemple
                        autoDailyTemple=next
                        val editor=prefs.edit().putBoolean(DailyTempleSync.KEY_AUTO_ENABLED,next)
                        if(next) {
                            editor.remove(DailyTempleSync.manualOverridePreferenceKey(accountScope))
                            editor.remove(DailyTempleSync.lastAppliedPreferenceKey(accountScope))
                        }
                        editor.apply()
                        analytics.logAutoDailyTempleToggled(next)
                    }
                )

                // Direct Language Toggle Pill Row
                SacredDrawerCard(
                    title=if(hindi) "English" else "हिंदी",
                    subtitle=if(hindi) "Switch app language to English" else "ऐप की भाषा हिंदी में बदलें",
                    leadingIcon={Icon(Icons.Outlined.Translate,null,tint=RitualGold,modifier=Modifier.size(22.dp))},
                    trailingContent={
                        Surface(
                            shape=RoundedCornerShape(50),
                            color=Color(0xFFEDE0CE),
                            border=BorderStroke(1.dp,Color(0x55B3833B))
                        ) {
                            Row(Modifier.padding(2.dp),verticalAlignment=Alignment.CenterVertically) {
                                Surface(
                                    shape=RoundedCornerShape(50),
                                    color=if(hindi) RitualInk else Color.Transparent,
                                    contentColor=if(hindi) cream else RitualInk
                                ) {
                                    Text("हिं",Modifier.padding(horizontal=8.dp,vertical=3.dp),fontSize=12.sp,fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold)
                                }
                                Surface(
                                    shape=RoundedCornerShape(50),
                                    color=if(!hindi) RitualInk else Color.Transparent,
                                    contentColor=if(!hindi) cream else RitualInk
                                ) {
                                    Text("EN",Modifier.padding(horizontal=8.dp,vertical=3.dp),fontSize=12.sp,fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold)
                                }
                            }
                        }
                    },
                    onClick={analytics.logDrawerItemSelected("language_toggle");hindi=!hindi;prefs.edit().putBoolean("hindi",hindi).apply();analytics.logLanguageChanged(hindi);menu=false}
                )

                if(BuildConfig.DEBUG) {
                    SacredDrawerCard(
                        title=tr("एक दिन आगे बढ़ाएँ (परीक्षण)","Pass a day (test)"),
                        subtitle=tr("मुरझाए फूलों व सफ़ाई अवस्था की जाँच करें","Test withered flowers & cleaning state"),
                        leadingIcon={Icon(Icons.Outlined.Schedule,null,tint=RitualGold,modifier=Modifier.size(22.dp))},
                        enabled=!busy,
                        onClick={
                            analytics.logDrawerItemSelected("debug_pass_day")
                            if(session.offeredFlowers.isEmpty()) {
                                val placement=IdolPlacement(selection)
                                val plateSlots=com.worship.nityamandir.data.FlowerAssets.plateFlowerSlots(selection,TempleSceneLayout.FLOWER_COUNT)
                                val sampleIndices=listOf(0,2,9,1,3,5)
                                var updated=session
                                for(deity in 0 until selection.deityCount) {
                                    for(slot in 0 until 3) {
                                        val flowerIdx=sampleIndices[(deity*3+slot)%sampleIndices.size]
                                        updated=updated.offerFlower(
                                            index=flowerIdx,
                                            deity=deity,
                                            position=placement.offering(deity,slot),
                                            flowerPath=plateSlots[flowerIdx%plateSlots.size]
                                        )
                                    }
                                }
                                session=updated
                                prefs.edit().putString(OfferedFlowerStorage.PREFS_KEY,OfferedFlowerStorage.encode(updated.offeredFlowers)).apply()
                            }
                            timeOffset+=AgingEngine.DAY_MS
                            now=System.currentTimeMillis()+timeOffset
                            prefs.edit().putLong("agingOffset",timeOffset).apply()
                            wipe=0f;cleanedAreas.clear();menu=false
                        }
                    )
                    SacredDrawerCard(
                        title=tr("उत्सव बदलें (परीक्षण)","Switch occasion (test)"),
                        subtitle=activeOccasion?.let { "${it.badge(hindi)} · ${it.title(hindi)}" } ?: tr("सामान्य दिन (कोई उत्सव नहीं)","Ordinary day (no festival)"),
                        leadingIcon={Icon(Icons.Outlined.Celebration,null,tint=RitualGold,modifier=Modifier.size(22.dp))},
                        enabled=!busy,
                        onClick={
                            val order=TempleOccasions.all.map {it.id} + TempleOccasions.OVERRIDE_NONE
                            val currentKey=activeOccasion?.id ?: TempleOccasions.OVERRIDE_NONE
                            val nextKey=order[(order.indexOf(currentKey)+1)%order.size]
                            occasionOverride=nextKey
                            prefs.edit().putString("occasionOverride",nextKey).apply()
                            val nextOccasion=TempleOccasions.byId(nextKey)
                            val nextSelection=nextOccasion?.presetSelection ?: com.worship.nityamandir.data.ShrineSelection()
                            selection=nextSelection
                            session=WorshipSession(deityCount=nextSelection.deityCount)
                            menu=false
                        }
                    )
                    SacredDrawerCard(
                        title=tr("प्रातः पूजा सूचना भेजें (परीक्षण)","Send 8:00 AM notification (test)"),
                        subtitle=tr("अभी पूजा स्मरण सूचना की जाँच करें","Preview morning puja notification now"),
                        leadingIcon={Icon(Icons.Outlined.NotificationsActive,null,tint=RitualGold,modifier=Modifier.size(22.dp))},
                        onClick={
                            analytics.logDrawerItemSelected("debug_test_morning_reminder")
                            menu=false
                            if(!com.worship.nityamandir.data.DailyPujaReminder.deliverReminderIfDue(context,forceForTest=true)) {
                                if(com.worship.nityamandir.data.DailyPujaReminder.needsRuntimePermissionRequest(context)) {
                                    notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    com.worship.nityamandir.data.DailyPujaReminder.openAppNotificationSettings(context)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

/** Glass temple medallion with the same pearl reflections as the ritual dock, plus golden highlight state after Punya coin collection. */
@Composable
private fun SacredMenuButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    impactPulse: Float = 0f,
    animateHighlight: Boolean = true,
    highlightStateDescription: String? = null
) {
    val shape = CircleShape
    var breathe = 0f
    var ringPhase = 0f
    if (highlighted && animateHighlight) {
        val transition = rememberInfiniteTransition(label = "SacredMenuHighlight")
        breathe = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "MenuGlowBreathe"
        ).value
        ringPhase = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "MenuPulseRing"
        ).value
    } else if (highlighted) {
        breathe = 0.65f
    }

    val buttonScale = 1f + 0.14f * impactPulse.coerceIn(0f, 1f) + (if (highlighted) 0.03f * breathe else 0f)
    val glassModifier = if (highlighted) {
        Modifier.templeGlassHighlighted(shape)
    } else {
        Modifier.templeGlass(shape, TempleGlassControlTint)
    }

    Box(
        modifier = modifier
            .size(48.dp)
            .drawBehind {
                if (highlighted || impactPulse > 0.01f) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val strength = maxOf(if (highlighted) (0.72f + 0.28f * breathe) else 0f, impactPulse)
                    val haloRadius = 38.dp.toPx() * (0.94f + 0.14f * strength)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x88FF9E2C).copy(alpha = 0.56f * strength),
                                Color(0x55D8AF52).copy(alpha = 0.32f * strength),
                                Color.Transparent
                            ),
                            center = center,
                            radius = haloRadius
                        ),
                        radius = haloRadius,
                        center = center,
                        blendMode = BlendMode.Screen
                    )
                    if (highlighted && animateHighlight) {
                        val ringRadius = 24.dp.toPx() + 13.dp.toPx() * ringPhase
                        val ringAlpha = (1f - ringPhase).coerceIn(0f, 1f) * 0.78f
                        drawCircle(
                            color = Color(0xFFFFE777).copy(alpha = ringAlpha),
                            radius = ringRadius,
                            center = center,
                            style = Stroke(width = 1.7.dp.toPx() * (1f - 0.45f * ringPhase)),
                            blendMode = BlendMode.Screen
                        )
                    }
                }
            }
            .drawWithContent {
                drawContent()
                if (highlighted) {
                    // Auspicious golden Punya coin jewel badge on the top-end rim (zero Text nodes).
                    val badgeScale = 0.94f + 0.12f * breathe + 0.12f * impactPulse.coerceIn(0f, 1f)
                    val badgeCenter = Offset(size.width - 5.dp.toPx(), 5.dp.toPx())
                    val badgeR = 5.8.dp.toPx() * badgeScale
                    drawCircle(
                        color = Color(0x551A0F07),
                        radius = badgeR + 1.6.dp.toPx(),
                        center = badgeCenter + Offset(0.5.dp.toPx(), 1.2.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0xFFFFFDF8),
                        radius = badgeR + 1.4.dp.toPx(),
                        center = badgeCenter
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFFDF8),
                                Color(0xFFFFCA3A),
                                Color(0xFFD85816)
                            ),
                            center = badgeCenter - Offset(badgeR * 0.25f, badgeR * 0.25f),
                            radius = badgeR * 1.35f
                        ),
                        radius = badgeR,
                        center = badgeCenter
                    )
                    drawCircle(
                        color = Color(0xFF9C5410).copy(alpha = 0.55f),
                        radius = badgeR * 0.62f,
                        center = badgeCenter,
                        style = Stroke(width = 0.8.dp.toPx())
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier
                .fillMaxSize()
                .testTag("sacred-menu-button")
                .graphicsLayer {
                    scaleX = buttonScale
                    scaleY = buttonScale
                }
                .then(glassModifier)
                .semantics {
                    this.contentDescription = contentDescription
                    if (highlighted && highlightStateDescription != null) {
                        this.stateDescription = highlightStateDescription
                    }
                },
            shape = shape,
            color = Color.Transparent,
            contentColor = RitualInk
        ) {
            Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension / 2f
                    // Subtle inner brass filigree ring (brightens when highlighted)
                    drawCircle(
                        color = if (highlighted) Color(0xB39C6514) else Color(0x44B3833B),
                        radius = r - 4.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = if (highlighted) 1.3.dp.toPx() else 1.dp.toPx())
                    )
                    // Four cardinal golden bindu accents on the inner ring
                    val dotR = 1.3.dp.toPx()
                    val ringR = r - 4.dp.toPx()
                    val accentColor = if (highlighted) Color(0xFFD85816) else Color(0xFFB3833B)
                    listOf(
                        Offset(cx, cy - ringR),
                        Offset(cx, cy + ringR),
                        Offset(cx - ringR, cy),
                        Offset(cx + ringR, cy)
                    ).forEach { pt ->
                        drawCircle(accentColor, radius = dotR, center = pt)
                    }

                    // Sacred Kalash / Lotus finial crest above the three ritual lines
                    val crestPath = Path().apply {
                        moveTo(cx, cy - 9.5.dp.toPx())
                        quadraticBezierTo(cx + 3.5.dp.toPx(), cy - 6.5.dp.toPx(), cx, cy - 5.dp.toPx())
                        quadraticBezierTo(cx - 3.5.dp.toPx(), cy - 6.5.dp.toPx(), cx, cy - 9.5.dp.toPx())
                        close()
                    }
                    drawPath(crestPath, accentColor)

                    // Three refined ceremonial menu bars with tapered proportions
                    val stroke = 2.1.dp.toPx()
                    val cap = StrokeCap.Round
                    // Top bar
                    drawLine(
                        color = RitualInk,
                        start = Offset(cx - 7.5.dp.toPx(), cy - 2.dp.toPx()),
                        end = Offset(cx + 7.5.dp.toPx(), cy - 2.dp.toPx()),
                        strokeWidth = stroke,
                        cap = cap
                    )
                    // Middle wider bar with golden/saffron highlight
                    drawLine(
                        color = if (highlighted) Color(0xFFB84C14) else Color(0xFF8C5E1A),
                        start = Offset(cx - 9.5.dp.toPx(), cy + 2.8.dp.toPx()),
                        end = Offset(cx + 9.5.dp.toPx(), cy + 2.8.dp.toPx()),
                        strokeWidth = stroke,
                        cap = cap
                    )
                    // Bottom bar
                    drawLine(
                        color = RitualInk,
                        start = Offset(cx - 6.5.dp.toPx(), cy + 7.6.dp.toPx()),
                        end = Offset(cx + 6.5.dp.toPx(), cy + 7.6.dp.toPx()),
                        strokeWidth = stroke,
                        cap = cap
                    )
                }
            }
        }
    }
}

@Composable
private fun SacredDrawerCard(
    title: String,
    subtitle: String,
    leadingIcon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    featured: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val bgBrush = if (featured) {
        Brush.horizontalGradient(listOf(Color(0xFFFDF3E1), Color(0xFFF5E1BE)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFFFFFDF9), Color(0xFFF8EFE2)))
    }
    val borderColor = if (featured) Color(0xFFB3833B) else Color(0x44B3833B)
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(if (featured) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (featured) 2.dp else 0.dp
    ) {
        Row(
            Modifier
                .background(bgBrush)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                Modifier.size(42.dp),
                shape = RoundedCornerShape(13.dp),
                color = if (featured) Color(0xFFEED3A1) else Color(0xFFF3E7D3),
                border = BorderStroke(1.dp, Color(0x40B3833B))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    leadingIcon()
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = if (featured) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (enabled) RitualInk else Color(0xFF8C8074)
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = Color(0xFF6E5D4F),
                    maxLines = 1
                )
            }
            if (trailingContent != null) {
                trailingContent()
            } else {
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = Color(0xFF9E7B42),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/** Separate window keeps the drawer above the altar's native SurfaceView. */
@Composable
private fun MandirNavigationDrawer(open: Boolean, onDismiss: () -> Unit, hindi: Boolean, content: @Composable ColumnScope.() -> Unit) {
    if (!open) return
    Dialog(onDismissRequest=onDismiss,
        properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x660D0B0A))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.CenterEnd
        ) {
            val drawerShape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
            Surface(
                Modifier
                    .fillMaxHeight()
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(0.88f)
                    .clickable(enabled = false) { },
                color = Color(0xFFFAF6EE),
                shape = drawerShape,
                shadowElevation = 20.dp,
                border = BorderStroke(
                    1.5.dp,
                    Brush.verticalGradient(listOf(Color(0xFFE8C878), Color(0xFFB3833B), Color(0xFFE8C878)))
                )
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFFFFDF8), Color(0xFFFAF3E6), Color(0xFFF3E7D3))
                            )
                        )
                        .safeDrawingPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Sacred Header with ornamental subtitle & close button
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (hindi) "ॐ · पवित्र मंदिर" else "OM · PAVITRA MANDIR",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = RitualGold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = if (hindi) "मंदिर विकल्प" else "Temple options",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Serif,
                                color = RitualInk
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFF3E7D3),
                            border = BorderStroke(1.dp, Color(0x55B3833B)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            IconButton(onClick = onDismiss, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = if (hindi) "बंद करें" else "Close navigation drawer",
                                    tint = RitualInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = Color(0x33B3833B), thickness = 1.dp)
                    content()
                }
            }
        }
    }
}
