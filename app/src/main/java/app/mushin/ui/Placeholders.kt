package app.mushin.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.mushin.data.Profile
import app.mushin.ui.components.T
import app.mushin.ui.components.Tab
import app.mushin.ui.components.TabCapsule
import app.mushin.ui.components.ts

/** Temporary: screens not yet moved over from the prototype. */
@Composable
fun ComingSoon(tab: Tab, onTab: (Tab) -> Unit) {
    Screen(overlay = { TabCapsule(tab, Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp), onTab) }) {
        T(tab.label, ts(30f, 800), Modifier.padding(start = 28.dp, top = 64.dp))
    }
}

@Composable
fun SplashGate(profile: Profile?, done: (Boolean) -> Unit) {
    var finished by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(profile, finished) { if (profile != null && finished) done(profile.onboarded) }
    app.mushin.ui.screens.SplashScreen { finished = true }
}

@Composable
fun OnboardingRoute(m: AppModel) {
    val oldState = m.profile.collectAsState()
    app.mushin.ui.screens.OnboardingScreen(initial = oldState.value?.takeIf { it.onboarded }, onDone = { p ->
        val old = oldState.value
        m.saveProfile(if (old != null && old.onboarded) old.copy(name = p.name, birth = p.birth, diagnoses = p.diagnoses, goals = p.goals, job = p.job, education = p.education, activity = p.activity) else p)
        m.root(Route.Tabs(if (old?.onboarded == true) Tab.Me else Tab.Now))
    })
}
