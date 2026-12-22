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

## Fluxo

1. A DSL (`core/model/dsl/ScreenBuilder.kt`) monta uma `ScreenDefinition(id, title, content: List<ScreenComponent>)`.
2. `CipoFlowComposeApp { screens(...); startScreenId = "..." }` (`compose/config/CipoFlowApp.kt`) cria um `NavHost`,
   com uma rota por `ScreenDefinition.id`, e trata as `Action`s (Navigate, GoBack, ShowToast→Snackbar, InputChanged→ignorada).
3. `ScreenRenderer.Render` desenha um Scaffold + TopAppBar + Column com scroll; `ComponentRenderer` faz um `when`
   sobre o `sealed interface ScreenComponent` e delega para `Render<Componente>`.

## Adicionar um componente novo (checklist)

1. `cipoflow-core/.../model/component/<Nome>.kt`: `data class <Nome>(override val id: String, ...) : ScreenComponent`.
2. Função na DSL em `ContentBuilder` (e um `<Nome>Builder` com `@ScreenDsl`, se tiver muitos parâmetros).
3. `cipoflow-compose/.../renderer/components/Render<Nome>.kt`.
4. Ramo novo no `when` de `ComponentRenderer.kt`. É obrigatório, porque `ScreenComponent` é sealed.
5. Exemplo de uso em `composeApp/.../App.kt`.

Componentes atuais: Text, Button, Section (renderizada como Card), Spacer, Image (Coil `AsyncImage`), Input (OutlinedTextField).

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
