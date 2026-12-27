package com.unmute.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.google.firebase.auth.FirebaseAuth
import com.unmute.app.data.repository.OnboardingPreferences
import com.unmute.app.ui.auth.LoginScreen
import com.unmute.app.ui.auth.RegisterScreen
import com.unmute.app.ui.caption.CaptionLiveScreen
import com.unmute.app.ui.classroom.ClassroomDetailScreen
import com.unmute.app.ui.classroom.CreateClassroomScreen
import com.unmute.app.ui.classroom.JoinClassroomScreen
import com.unmute.app.ui.home.HomeScreen
import com.unmute.app.ui.lecturer.LecturerSessionScreen
import com.unmute.app.ui.notes.LectureNotesScreen
import com.unmute.app.ui.onboarding.OnboardingScreen
import com.unmute.app.ui.profile.ProfileScreen
import com.unmute.app.ui.speechtest.SpeechTestScreen
import kotlinx.serialization.Serializable

@Serializable
data object OnboardingRoute

@Serializable
data object HomeRoute

@Serializable
data class ClassroomDetailRoute(val classroomId: String)

@Serializable
data class CaptionLiveRoute(val sessionId: String)

@Serializable
data class LectureNotesRoute(val sessionId: String)

@Serializable
data object SpeechTestRoute

@Serializable
data class LecturerSessionRoute(val classroomId: String, val classroomName: String)

@Serializable
data object ProfileRoute

@Serializable
data object LoginRoute

@Serializable
data object RegisterRoute

@Serializable
data object CreateClassroomRoute

@Serializable
data object JoinClassroomRoute

@Composable
fun UnmuteNavHost() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val onboardingPreferences = remember(context) { OnboardingPreferences(context) }
    val startDestination: Any = remember {
        val isSignedIn = runCatching { FirebaseAuth.getInstance().currentUser != null }.getOrDefault(false)
        if (isSignedIn) {
            onboardingPreferences.markCompleted()
            HomeRoute
        } else if (!onboardingPreferences.hasCompleted()) {
            OnboardingRoute
        } else {
            HomeRoute
        }
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable<OnboardingRoute> {
            OnboardingScreen(
                onFinished = {
                    onboardingPreferences.markCompleted()
                    navController.navigate(HomeRoute) {
                        popUpTo<OnboardingRoute> { inclusive = true }
                    }
                },
            )
        }
        composable<HomeRoute> {
            HomeScreen(
                onLogin = { navController.navigate(LoginRoute) },
                onCreateClassroom = { navController.navigate(CreateClassroomRoute) },
                onJoinClassroom = { navController.navigate(JoinClassroomRoute) },
                onOpenClassroom = { classroomId ->
                    navController.navigate(ClassroomDetailRoute(classroomId))
                },
                onOpenProfile = { navController.navigate(ProfileRoute) },
            )
        }
        composable<ProfileRoute> {
            ProfileScreen(
                onBack = { navController.popBackStack() },
                onLoggedOut = { navController.popBackStack<HomeRoute>(inclusive = false) },
                onOpenMicCheck = { navController.navigate(SpeechTestRoute) },
            )
        }
        composable<ClassroomDetailRoute> { entry ->
            val route = entry.toRoute<ClassroomDetailRoute>()
            ClassroomDetailScreen(
                classroomId = route.classroomId,
                onBack = { navController.popBackStack() },
                onStartSession = { classroomId, classroomName ->
                    navController.navigate(LecturerSessionRoute(classroomId, classroomName))
                },
                onJoinLiveSession = { sessionId ->
                    navController.navigate(CaptionLiveRoute(sessionId))
                },
                onOpenNotes = { sessionId ->
                    navController.navigate(LectureNotesRoute(sessionId))
                },
            )
        }
        composable<CaptionLiveRoute> { entry ->
            val route = entry.toRoute<CaptionLiveRoute>()
            CaptionLiveScreen(
                sessionId = route.sessionId,
                onBack = { navController.popBackStack() },
                onOpenNotes = {
                    navController.navigate(LectureNotesRoute(route.sessionId)) {
                        popUpTo<CaptionLiveRoute> { inclusive = true }
                    }
                },
                onOpenSession = { sessionId ->
                    navController.navigate(CaptionLiveRoute(sessionId)) {
                        popUpTo<CaptionLiveRoute> { inclusive = true }
                    }
                },
            )
        }
        composable<LectureNotesRoute> { entry ->
            val route = entry.toRoute<LectureNotesRoute>()
            LectureNotesScreen(
                sessionId = route.sessionId,
                onBack = { navController.popBackStack() },
            )
        }
        composable<LecturerSessionRoute> { entry ->
            val route = entry.toRoute<LecturerSessionRoute>()
            LecturerSessionScreen(
                classroomId = route.classroomId,
                classroomName = route.classroomName,
                onBack = { navController.popBackStack() },
                onOpenNotes = { sessionId ->
                    navController.navigate(LectureNotesRoute(sessionId)) {
                        popUpTo<LecturerSessionRoute> { inclusive = true }
                    }
                },
            )
        }
        composable<SpeechTestRoute> {
            SpeechTestScreen(onBack = { navController.popBackStack() })
        }
        composable<LoginRoute> {
            LoginScreen(
                onBack = { navController.popBackStack() },
                onLoggedIn = { navController.popBackStack<HomeRoute>(inclusive = false) },
                onOpenRegister = { navController.navigate(RegisterRoute) },
            )
        }
        composable<RegisterRoute> {
            RegisterScreen(
                onBack = { navController.popBackStack() },
                onRegistered = { navController.popBackStack<HomeRoute>(inclusive = false) },
            )
        }
        composable<CreateClassroomRoute> {
            CreateClassroomScreen(onBack = { navController.popBackStack() })
        }
        composable<JoinClassroomRoute> {
            JoinClassroomScreen(onBack = { navController.popBackStack() })
        }
    }
}