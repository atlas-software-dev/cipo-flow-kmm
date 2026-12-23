# CipoFlow KMM

Biblioteca Kotlin Multiplatform publicada no Maven Central que gera telas Compose Multiplatform
a partir de uma DSL (`screen { content { ... } }`) ou da instanciação direta dos modelos.
Alvos: Android + iOS (iosArm64, iosSimulatorArm64). O `iosX64` saiu porque o CMP 1.13 não o publica mais.

Análise detalhada, bugs conhecidos e backlog: [docs/ANALISE.md](docs/ANALISE.md).

## Módulos

| Módulo | Artefato | Papel |
|---|---|---|
| `cipoflow-core` | `dev.atlassoftware.libs:cipoflow-core` | Kotlin puro, sem dependências. Modelos (`ScreenDefinition`, `ScreenComponent`, `Action`) e a DSL. |
| `cipoflow-compose` | `dev.atlassoftware.libs:cipoflow-compose` | Renderização Compose: `CipoFlowComposeApp`, `ScreenRenderer`, `ComponentRenderer`, `Render*`. Usa Navigation Compose e Coil 3. |
| `composeApp` | (não publicado) | UI do sample compartilhada (`App()`) + `MainViewController` iOS. Lib KMP. |
| `androidApp` | (não publicado) | App Android do sample (`MainActivity`, manifest, res). Com AGP 9, `com.android.application` não pode ficar no mesmo módulo que o plugin KMP. |

Pacote base: `dev.atlassoftware.libs.cipoflow.{core,compose}`.

## Princípio de design

**Os modelos são dados puros. O comportamento vem do app pelo `CipoFlowDelegate`.**
Parse de JSON (server-driven UI) e HTTP ficam **fora da lib**: o app consumidor converte JSON em modelos e implementa o delegate.
Não adicione lambdas aos modelos nem kotlinx.serialization/Ktor ao core/compose (o Ktor só entra no `iosMain`, para as imagens do Coil).

## Fluxo

1. A DSL (`core/model/dsl/ScreenBuilder.kt`) monta telas do `sealed interface Screen`:
   - `ScreenDefinition(id, title, content)`: tela de conteúdo livre (`screen { }`).
   - `FormScreen(id, title, sections, submitText, onSuccess)`: formulário em seções com botão de envio (`formScreen { }`).
   - `SettingsScreen(id, title, groups)`: grupos de campos e `linkRow`/`infoRow` (`settingsScreen { group { items { } } }`).
     Sem botão de envio: valores vêm de `delegate.loadSettings` ao abrir; cada mudança (`InputChanged`) chama
     `delegate.onSettingChanged` em série (`saveMutex`) e reverte para `committedValues` se o app recusar (`compose/state/SettingsSync.kt`).
   - `ListScreen(id, title, layout, pageSize, ...)`: lista paginada de `ListItem` carregada por `delegate.loadPage` (`listScreen { }`).
     Layouts: `Cards` (padrão) ou `Table(columns)` (`table { column(title, width, alignment) }`, células em `ListItem.cells`).
     As larguras vêm de `computeColumnWidths`: estica para preencher a tela ou rola na horizontal, com cabeçalho e linhas compartilhando o mesmo `ScrollState`.
2. `CipoFlowComposeApp(delegate = ...) { screens(...); startScreenId = "..." }` (`compose/config/CipoFlowApp.kt`) cria um `NavHost`
   com uma rota por `Screen.id`. Cada rota tem um `ScreenState` (`compose/state/`: valores dos inputs, erros, `isSubmitting`).
3. Ações: `dispatch` chama primeiro `delegate.onAction(action)`. Se retornar `false`, aplica o padrão
   (Navigate, GoBack, ShowToast→Snackbar, Submit→`submitForm`; InputChanged, ItemClicked e Custom são ignoradas).
   Listas: um `ListState` por `ListScreen` (`compose/state/ListState.kt`), guardado no nível do app, cuida de primeira página,
   loadMore, refresh e retry. O `RenderListScreen` usa `LazyColumn` + `PullToRefreshBox` fora da `Column` com scroll.
4. `Action.Submit(formId)` → `submitForm`: valida os obrigatórios (`core/model/form/FormValidation.kt`) → `delegate.onSubmit(formId, data)`
   → `SubmitResult.Success` (mensagem + `then` ou `FormScreen.onSuccess`) ou `Error` (mensagem + `fieldErrors` nos inputs).
5. `ScreenRenderer.Render` desenha o Scaffold comum e o corpo conforme o tipo de `Screen`. `ComponentRenderer` faz um `when`
   sobre o `sealed interface ScreenComponent`.

## Adicionar um componente novo (checklist)

1. `cipoflow-core/.../model/component/<Nome>.kt`: `data class <Nome>(override val id: String, ...) : ScreenComponent`.
2. Função na DSL em `ContentBuilder` (e um `<Nome>Builder` com `@ScreenDsl`, se tiver muitos parâmetros).
3. `cipoflow-compose/.../renderer/components/Render<Nome>.kt`.
4. Ramo novo no `when` de `ComponentRenderer.kt`. É obrigatório, porque `ScreenComponent` é sealed.
5. Exemplo de uso em `composeApp/.../App.kt`.

Componentes atuais: Text, Button, Section (renderizada como Card), Spacer, Image (Coil `AsyncImage`) e os campos (`sealed interface FormField`):
Input (texto, número e data com `DatePickerDialog`), Checkbox, Switch, Select e RadioGroup. Todo campo guarda o valor como String no `ScreenState`
(checkbox e switch: "true"/"false"; select e radio: o `value` da opção) e se liga ao estado por `rememberFieldBinding` (`compose/state/FieldBinding.kt`).
Um campo novo implementa `FormField` (`isRequired`, `isEnabled`, `initialFieldValue`, `isEmptyValue`).

## Adicionar um tipo de tela novo

1. `core/model/screen/<Tipo>Screen.kt` implementando `Screen` (dados puros).
2. Ramo em `Screen.inputs()` (`FormValidation.kt`), que tem um `when` exaustivo.
3. DSL `<tipo>Screen(id) { }` em `ScreenBuilder.kt`.
4. Corpo em `compose/renderer/components/Render<Tipo>Screen.kt` + ramo no `when` do `ScreenRenderer`.
5. Se precisar de dados ou ações do app, adicione um método **com implementação padrão** ao `CipoFlowDelegate`.

## Testes

- `./gradlew testAndroidHostTest` roda o `commonTest` de todos os módulos na JVM.
- Core: DSL, validação, ações, ListScreen. Compose: definição do app, `ScreenState` (com o Saver), `submitForm` e `ListState` (`kotlinx-coroutines-test`).
- Os renderers (UI) ainda não têm testes.

## Build / publicação

- Versões em `gradle/libs.versions.toml`: Kotlin 2.5.0, AGP 9.4.1, Gradle 9.8.2, CMP 1.13.0, Coil 3.7.0, compileSdk 37.2.
  AGP e Gradle estão no limite da faixa que o Kotlin 2.5.0 suporta (AGP ≤ 9.4.1, Gradle ≤ 9.8.x). Confira essa faixa antes de subir as versões.
- Os módulos KMP usam `com.android.kotlin.multiplatform.library` com `kotlin { android { ... } }`. Não use `androidLibrary {}` (descontinuado) nem `com.android.library`.
- As dependências Compose usam coordenadas diretas do catálogo (`libs.compose.*`), não os acessores `compose.*` do plugin.
- Versão da lib fixada como `version = "1.0.0"` em cada `build.gradle.kts` dos módulos: atualizar nos dois.
- Publicação: plugin vanniktech 0.37.0, workflow `.github/workflows/publish.yml`, disparado por um GitHub Release.
- CI: `.github/workflows/gradle.yml` (iosSimulatorArm64Test no macOS; testAndroidHostTest + :androidApp:assembleDebug no Ubuntu).
- Comandos úteis: `./gradlew :androidApp:assembleDebug` (ou `installDebug`), `./gradlew testAndroidHostTest`,
  `./gradlew publishToMavenLocal`. A assinatura só roda se houver `signingInMemoryKey`.
- No Windows o `JAVA_HOME` não está definido: use `export JAVA_HOME=/c/Users/pfigueiro/.jdks/jdk-17.0.21.1+2`.
  O primeiro build leva mais de 10 min, por causa dos downloads. Os alvos iOS não compilam no Windows.

## Convenções

- Comentários e KDoc misturam português e inglês. Mensagens de commit em português.
- Os nomes dos modelos colidem com os do Compose (`Text`, `Button`, `Image`, `Spacer`). Nos renderers, importe os do Compose com alias (`as ComposeText`).
- Por serem de outro módulo, as propriedades dos modelos não recebem smart cast no módulo compose: use `?.let` em vez de `!!`.
