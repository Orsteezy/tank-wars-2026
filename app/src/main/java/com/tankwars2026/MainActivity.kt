package com.tankwars2026

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tankwars2026.engine.GameViewModel
import com.tankwars2026.model.GameScreen
import com.tankwars2026.ui.screens.*
import com.tankwars2026.ui.theme.TankWars2026Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()

        setContent {
            TankWars2026Theme {
                val vm: GameViewModel = viewModel()
                val state by vm.uiState.collectAsState()

                when (state.screen) {
                    GameScreen.MAIN_MENU -> MainMenuScreen(
                        soundEnabled = state.soundEnabled,
                        onQuickPlay = vm::startQuickPlay,
                        onCustomMatch = vm::openMatchSetup,
                        onToggleSound = vm::toggleSound
                    )

                    GameScreen.MATCH_SETUP -> MatchSetupScreen(
                        settings = state.settings,
                        onBack = vm::returnToMainMenu,
                        onAddPlayer = vm::addPlayer,
                        onRemovePlayer = vm::removePlayer,
                        onUpdatePlayer = vm::updatePlayer,
                        onUpdateSettings = vm::updateSettings,
                        onOpenSandbox = { vm.setSandboxDialogVisible(true) },
                        onStartMatch = { vm.startNewMatch() }
                    )

                    GameScreen.BATTLE -> BattleScreen(
                        state = state,
                        terrain = vm.terrain,
                        onAdjustAngle = vm::adjustAngle,
                        onSetAngle = vm::setAngle,
                        onAdjustPower = vm::adjustPower,
                        onSetPower = vm::setPower,
                        onAimWorldPoint = vm::aimTowardWorldPoint,
                        onFire = vm::fireActiveWeapon,
                        onMoveTank = vm::moveActiveTank,
                        onOpenWeaponSheet = vm::setWeaponSheetVisible,
                        onSelectWeapon = vm::selectWeapon,
                        onOpenSandbox = { vm.setSandboxDialogVisible(true) },
                        onSetFastForward = vm::setFastForward,
                        onToggleSound = vm::toggleSound,
                        onExitToMenu = vm::returnToMainMenu
                    )

                    GameScreen.SHOP -> {
                        val shopper = state.tanks.getOrNull(state.shopPlayerIndex)
                        if (shopper != null) {
                            ShopScreen(
                                tank = shopper,
                                nextRoundNumber = state.currentRound + 1,
                                onBuyWeapon = vm::buyWeapon,
                                onBuyDefense = vm::buyDefense,
                                onDoneShopping = vm::finishCurrentPlayerShopping
                            )
                        }
                    }

                    GameScreen.ROUND_SUMMARY -> RoundSummaryScreen(
                        roundNumber = state.currentRound,
                        totalRounds = state.settings.totalRounds,
                        stats = state.roundStats,
                        onContinueToShop = vm::proceedFromRoundSummary
                    )

                    GameScreen.MATCH_OVER -> MatchOverScreen(
                        stats = state.roundStats,
                        onPlayAgain = { vm.startNewMatch() },
                        onMainMenu = vm::returnToMainMenu
                    )
                }

                if (state.showSandboxDialog) {
                    SandboxLoadoutDialog(
                        loadout = state.settings.sandboxLoadout,
                        onMaxAll = vm::maxOutSandboxLoadout,
                        onResetClassic = vm::resetSandboxLoadout,
                        onToggleHumanOnly = vm::toggleSandboxHumanOnly,
                        onAdjustWeapon = vm::updateSandboxWeaponAmmo,
                        onToggleWeaponMax = vm::toggleSandboxWeaponMax,
                        onUpdateArmor = vm::updateSandboxArmor,
                        onDismiss = { vm.setSandboxDialogVisible(false) }
                    )
                }
            }
        }
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
