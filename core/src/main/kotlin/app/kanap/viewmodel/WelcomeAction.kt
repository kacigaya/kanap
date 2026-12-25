package app.kanap.viewmodel

sealed interface WelcomeAction {
    data object OnContinueClick : WelcomeAction

    data object OnLearnMoreClick : WelcomeAction
}
