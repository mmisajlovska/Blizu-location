# Близу — Compose тема и компоненти

Заеднички модул за сите седум тимови. **Тим 1** го додава во `android/core/designsystem` (namespace `mk.ukim.finki.blizu.core.designsystem`); другите тимови само зависат од него.

## 1. Датотеки

| Датотека | Каде оди |
| --- | --- |
| `Color.kt`, `Type.kt`, `Dimens.kt`, `Theme.kt`, `Components.kt` | `core/designsystem/src/main/java/mk/ukim/finki/blizu/core/designsystem/` |
| `res/drawable-nodpi/finki_logo.png`, `res/drawable/blizu_mark.xml`, `res/drawable/blizu_mark_dark.xml` | `core/designsystem/src/main/res/drawable…/` |
| `res/mipmap-*/ic_launcher*.png`, `res/mipmap-anydpi-v26/ic_launcher*.xml`, `res/drawable/ic_launcher_foreground.xml`, `res/drawable/ic_launcher_monochrome.xml`, `res/values/ic_launcher_background.xml` | `app/src/main/res/` (иконата на апликацијата; ги заменува постоечките `ic_launcher` од шаблонот на Android Studio) |
| `res/font/montserrat_regular.ttf`, `montserrat_bold.ttf` | `core/designsystem/src/main/res/font/` |
| `res/values/colors.xml`, `res/values/themes.xml`, `res/values-night/themes.xml` | `app/src/main/res/` (системскиот splash) |
| `LICENSE-Montserrat-OFL.txt` | во корен на репозиториумот (лиценца на фонтот) |

Ако namespace-от на модулот е различен, сменете го `package` на врвот од секоја `.kt` датотека или додајте `import <ваш.namespace>.R`.

## 2. Зависности (`core/designsystem/build.gradle.kts`)

```kotlin
dependencies {
    implementation(platform("androidx.compose:compose-bom:<верзија од каталогот на курсот>"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
```

Во `app/build.gradle.kts` додадете и `implementation("androidx.core:core-splashscreen:<верзија од каталогот на курсот>")`.

## 3. Употреба

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()                 // системски splash: икона врз finki_cream
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FinkiTheme {
                val ready by viewModel.ready.collectAsStateWithLifecycle()
                if (!ready) {
                    FinkiSplashScreen(moduleName = "Потсетници и известувања")
                } else {
                    AppNavHost()
                }
            }
        }
    }
}
```

- Бои: `MaterialTheme.colorScheme.primary` итн.; статуси и лого: `FinkiTheme.extra.statusOk`, `FinkiTheme.extra.logoPlate`.
- Простор и големини: `FinkiDimens.Space4`, `FinkiDimens.TargetMin`.
- Знак: `BlizuMark()` (сам ја избира светлата или темната верзија).
- Компоненти: `FinkiPrimaryButton`, `FinkiSecondaryButton`, `FinkiOutlinedButton`, `FinkiSosButton`, `StatusBadge`, `ActionTile`, `InfoCard`, `FinkiLogo`, `FinkiFooter`, `FinkiSplashScreen`.
- Тим 7 за ноќна сесија: `FinkiTheme(darkTheme = true) { … }`.

## 4. Правила

- Не дефинирајте свои бои, фонтови или облици во модулите на тимовите. Ако нешто недостасува, побарајте го да се додаде тука.
- Не вклучувајте dynamic color (Material You): сите уреди треба да ги имаат FINKI боите.
- Логото е само на `FinkiSplashScreen` и `FinkiFooter`. Не го ставајте во TopAppBar.
- Тестирајте ги екраните со TalkBack, со големина на фонт 200% и во темна тема, на физички уред.
