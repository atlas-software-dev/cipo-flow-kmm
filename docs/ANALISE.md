# Análise do projeto: CipoFlow KMM (v2.0.0)

Data da análise: 2026-12-21, commit `2dfad49`.

Estado geral: a base está limpa e pequena (~20 arquivos Kotlin). A separação core/compose está correta
e a DSL é idiomática (`@DslMarker`, builders). Os principais problemas estão na **publicação**
(o consumidor não consegue usar só o `cipoflow-compose`), no **iOS** (imagens não carregam)
e na **falta de extensibilidade e de estado** (formulários sem valores, componentes e ações fechados).

---

## 🔴 Bugs (alta prioridade)

### B1. `cipoflow-core` declarado como `implementation` no módulo compose
[cipoflow-compose/build.gradle.kts](../cipoflow-compose/build.gradle.kts): `implementation(project(":cipoflow-core"))`.
A API pública do compose expõe tipos do core (`ScreenDefinition`, `Action`, `CipoFlowAppBuilder.screens(...)`),
mas com `implementation` o core entra no POM/Gradle module como *runtime*. Um consumidor que declara só
`cipoflow-compose` não compila `screen { }` nem `Action.Navigate`.
**Correção:** `api(project(":cipoflow-core"))`.

### B2. Imagens não carregam no iOS
`coil-network-okhttp` está só em `androidMain`. O Coil 3 não traz fetcher de rede por padrão, então no iOS
o `AsyncImage` com URL HTTP falha sem mostrar nenhum erro.
**Correção:** usar `coil-network-ktor3` em `commonMain` + `ktor-client-okhttp` (android) / `ktor-client-darwin` (ios),
ou adicionar só `ktor-client-darwin` em `iosMain` junto com `coil-network-ktor3`.

### B3. `startScreenId` vazio derruba o app
[CipoFlowApp.kt:49](../cipoflow-compose/src/commonMain/kotlin/dev/atlassoftware/libs/cipoflow/compose/config/CipoFlowApp.kt#L49)
usa `app.startScreenId` direto, e o default do builder é `""`. Se o usuário esquecer de definir o `startScreenId`,
o `NavHost` lança uma exceção. Já existe `CipoFlowComposeAppDefinition.getStartScreen()` com fallback para a
primeira tela, mas **ela nunca é chamada**.
**Correção:** `startDestination = app.getStartScreen().id`.

### B4. `Action.Navigate` para uma tela inexistente gera crash
[CipoFlowApp.kt:55](../cipoflow-compose/src/commonMain/kotlin/dev/atlassoftware/libs/cipoflow/compose/config/CipoFlowApp.kt#L55):
`navController.navigate(id)` lança `IllegalArgumentException` se a rota não existir. Validar contra o
`screenRegistry` (que hoje é criado e fornecido, mas não é usado em lugar nenhum) e logar ou ignorar.
Também vale validar IDs de tela duplicados no `build()`.

### B5. O conteúdo rola por baixo da TopAppBar
[ScreenRenderer.kt:51-55](../cipoflow-compose/src/commonMain/kotlin/dev/atlassoftware/libs/cipoflow/compose/renderer/ScreenRenderer.kt#L51-L55):
`.verticalScroll(...)` vem **antes** de `.padding(paddingValues)`, então o padding do Scaffold fica dentro
da área rolável, e ao rolar o conteúdo passa por baixo da barra.
**Correção:** `.padding(paddingValues).verticalScroll(...).padding(16.dp)`.

### B6. Os valores dos inputs se perdem
- `Action.InputChanged -> {}` em [CipoFlowApp.kt:66](../cipoflow-compose/src/commonMain/kotlin/dev/atlassoftware/libs/cipoflow/compose/config/CipoFlowApp.kt#L66):
  os valores não são guardados em lugar nenhum. Um botão "Submit" não tem como ler o formulário.
- [RenderInput.kt:30](../cipoflow-compose/src/commonMain/kotlin/dev/atlassoftware/libs/cipoflow/compose/renderer/components/RenderInput.kt#L30)
  usa `remember` (e não `rememberSaveable`) e o estado é local. Ao navegar e voltar, ou ao rotacionar a tela, o texto some.
- `onValueChangeAction` dispara a cada tecla (um `ShowToast` ali vira spam).

### B7. Import JVM no `commonMain` do sample
[composeApp/.../App.kt:10](../composeApp/src/commonMain/kotlin/org/example/poke/App.kt#L10): `import java.nio.file.Files.size`
não é usado e quebra a compilação assim que o alvo iOS for adicionado ao `composeApp`.

### B8. O Gradle wrapper 9.0 não builda o projeto
O commit `2dfad49` mudou `gradle-wrapper.properties` de 8.13 para 9.0. O KGP 2.1.10 chama
`ProjectDependency.getDependencyProject()`, que foi removido no Gradle 9, e o build falha na configuração
(`transformCommonMainDependenciesMetadata`). Isso também afeta o `publish.yml`.
**Correção:** voltar para 8.13 **ou** subir Kotlin para 2.2.x+ (com o CMP e o AGP compatíveis).
Com 8.13 o build Android passa (verificado em 2026-12-21).

### Atualização feita em 2026-12-21 (resolve B8)
Kotlin 2.1.10 → **2.5.0**, AGP 8.10.1 → **9.4.1**, Gradle 9.0 → **9.8.2**, CMP 1.8.2 → **1.13.0**,
navigation 2.8.0-alpha10 → 2.10.0, Coil 3.0.4 → 3.7.0, vanniktech 0.34 → 0.37, compileSdk 35 → **37.2**.
- Libs migradas para `com.android.kotlin.multiplatform.library` (`kotlin { android { } }`), seguindo o padrão do procnh-kmm.
- O sample foi dividido em `composeApp` (KMP) + `androidApp` (application).
- ⚠️ **Mudança que quebra compatibilidade:** o `iosX64` foi removido (o CMP 1.13 não publica mais esse alvo). Quem usa simulador em Mac Intel perde suporte, então isso combina com a v2.0.0 e não com uma 1.0.1.
- ⚠️ O `compileSdk` 37.2 vale para quem consome a lib, porque as dependências exigem.
- A assinatura no vanniktech passou a ser condicional (`signingInMemoryKey`), para que o `publishToMavenLocal` funcione localmente.
- Verificado: `:androidApp:assembleDebug`, `testAndroidHostTest`, `publishToMavenLocal` (POM com o core em escopo `compile`).
  **Não verificado:** a compilação iOS (precisa de Mac/CI).

### Novos avisos depois da atualização
- `RenderInput`: `PasswordVisualTransformation`/`VisualTransformation` foram descontinuados. Migrar para a API `TextFieldState`
  (`OutlinedTextField(state = ...)` + `OutlinedSecureTextField` para senha). Combina com o trabalho de estado de formulário da v2.

---

## 🟠 Problemas de publicação / build

- **P1. A dependência alpha vai como `api`:** `navigation-compose 2.8.0-alpha10` está exposta transitivamente para quem consome
  a lib. Atualize para uma versão estável (2.8.x/2.9.x) e avalie se ela precisa mesmo ser `api`.
- **P2. `api(compose.materialIconsExtended)`:** é um artefato enorme, usado só por `ArrowBack`, que já existe no
  `material-icons-core`. Além disso, o JetBrains descontinuou os ícones extended em versões novas do CMP. Troque por `materialIconsCore`
  (ou um ícone vetorial próprio) e use `implementation`.
- **P3. Versão fixada:** `version = "1.0.0"` (hoje 2.0.0) aparece duplicada nos dois módulos e não vem da tag do release.
  Mover para `gradle.properties` (`VERSION_NAME`, que o vanniktech já entende) ou derivar de `GITHUB_REF_NAME` no workflow.
  Centralizar também `group` e o bloco `pom {}`, hoje duplicados (via um convention plugin ou o `gradle.properties` do vanniktech).
- **P4. POM:** `developer.url = "albertklik.github.io"` está sem `https://`. O `description` é genérico.
- **P5. Sem `explicitApi()` nem binary-compatibility-validator.** Em uma lib pública isso evita expor sem querer
  APIs internas (`ScreenRenderer`, os `Render*`, `LocalScreenRegistry` são todos públicos) e detecta quebras de ABI na v2.
- **P6. `data class` na API pública:** adicionar um campo na v2 muda a assinatura do construtor e do `copy()`, o que quebra o binário
  de quem compilou contra a v1. Aceitável em uma major nova, mas convém decidir a estratégia (builders + `@JvmOverloads` não se aplica a KMP;
  considere classes normais com `equals/hashCode` ou aceitar a quebra só nas majors).
- **P7. CI ([gradle.yml](../.github/workflows/gradle.yml)):** ✅ actions e tasks atualizadas em 2026-12-21 (ainda sem testes). Antes: actions desatualizadas (`checkout@v3`, `setup-java@v3`,
  `gradle-build-action` foi substituída por `gradle/actions/setup-gradle@v4`). A chave de cache `hashFiles('**/.lock')`
  não corresponde a nenhum arquivo. Não há nenhum teste nos módulos da lib, então a CI só verifica a compilação.
- **P8. `publish.yml`** usa JDK 21 e a CI usa JDK 17. Padronize.

---

## 🟡 Qualidade / design

- **Q1.** ✅ 2026-12-23: 95 testes (formulário, lista, tabela, campos, configurações); antes, 58 testes (incluindo ListScreen/ListState); antes, 39 testes (core: DSL, validação, ações; compose: definição do app, ScreenState, submitForm). Ainda faltam testes de UI dos renderers. Antes: **nenhum teste** em `cipoflow-core`. A DSL é facilmente testável em `commonTest` (o builder gera a árvore esperada,
  ids, defaults). O único teste existente é o `assertEquals(3, 1+2)` do template.
- **Q2. A lib fecha a extensão:** `ScreenComponent`, `Screen` e `Action` são `sealed`. O consumidor não consegue:
  - criar um componente próprio (precisaria de um registro `KClass → @Composable renderer`);
  - tratar uma ação própria, porque **`CipoFlowComposeApp` não tem parâmetro `onAction`**. O app hospedeiro não fica sabendo
    de nada (submit de formulário, analytics, chamada de API). Esse é provavelmente o gap mais importante para a v2.
- **Q3. `LocalScreenRegistry` e `LocalNavController`** são fornecidos e nunca lidos. Remova-os ou use-os (B4).
- **Q4. `remember(definition, block)`:** se o lambda `block` não for memoizado (por exemplo, quando captura estado instável),
  a definição é reconstruída a cada recomposição e o `NavHost` recebe uma lista nova de telas.
- **Q5. Estilo fixo nos componentes:** `RenderText` usa `labelMedium` (pequeno demais para texto corrido), não há
  variantes (título, corpo, legenda), cor, alinhamento ou peso. `RenderSection` usa `headlineMedium` e desenha o título mesmo quando ele é `""`.
  O `Button` não tem variantes (outlined, text, tonal), nem `enabled`, nem ícone.
- **Q6. Image:** não tem placeholder, estado de erro nem loading. Usa `!!` (dá para trocar por `let`). Não suporta
  recursos locais, só URL. A `alignment` só afeta o conteúdo dentro do box, não a posição da imagem na coluna (com
  `width=120` a imagem fica à esquerda, o que no sample parece não ser o pretendido).
- **Q7. Input:** `InputType.Date.format` é ignorado (é só texto livre com teclado numérico, sem máscara nem DatePicker).
  `isSingleLine=false` com o default `maxLines=1` não fica multilinha. `isRequired` só acrescenta "*" e não valida nada.
- **Q8. DSL:** o `id` é obrigatório em todo componente, até no `spacer` e no `text` (é verboso e não há checagem de duplicados).
  Considere ids opcionais ou gerados. `ScreenBuilder.title` tem default `""`.
- **Q9. `object GoBack`** → `data object` (melhor `toString`).
- **Q10. Os nomes colidem com o Compose** (`Text`, `Button`, `Image`, `Spacer`). Quem consome a lib vai precisar de aliases nos
  imports. Considere prefixos (`CfText`) ou só documentar isso.
- **Q11.** ❌ **Fora do escopo (decisão de 2026-12-22):** o parse de JSON fica com o app consumidor; os modelos devem continuar dados puros. Antes: **sem serialização:** para *server-driven UI* (receber a tela em JSON) faltaria `kotlinx.serialization`
  com `@Serializable` + polimorfismo nos sealed. Se isso estiver nos planos, é melhor decidir antes da v2, porque afeta os modelos.
- **Q12. Theming:** a lib depende de o consumidor envolver tudo em `MaterialTheme`. Não há tokens próprios nem configuração.

---

## 🧹 Limpeza do repositório

- **README.md descreve outra biblioteca** (bridge de `StateFlow`/`Combine`, coordenada `dev.atlas-software:cipo-flow-kmm`,
  classe `CipoFlow` que não existe). As coordenadas reais são `dev.atlassoftware.libs:cipoflow-core` / `cipoflow-compose`.
  O badge de build aponta para `build.yml` (o workflow se chama `gradle.yml`), o logo é um placeholder e o `CONTRIBUTING.md` não existe.
  **Reescrever com exemplos reais da DSL.**
- `composeApp`: o pacote `org.example.poke`, `Greeting`, `Platform`/`getPlatform` e o teste fake são sobras do template.
  `iosMain` existe, mas **nenhum alvo iOS está configurado** e não há projeto `iosApp` (Xcode), então o sample nunca roda no iOS.
  O `compileSdk`/`minSdk` estão fixados no build em vez de vir do catálogo.
- `images/`: são screenshots do guia de publicação do template e não são referenciadas em lugar nenhum.
- `Screen` (sealed interface) tem uma única implementação: avalie se a abstração precisa existir.
- Linhas em branco sobrando no final de `ScreenDefinition.kt`.

---

## 📋 Backlog sugerido para a v2

### Correções antes de qualquer feature (podem sair numa 1.0.1)
- [x] B1 `api(project(":cipoflow-core"))`
- [x] B2 fetcher de rede do Coil no iOS (coil-network-ktor3 + ktor-client-darwin em iosMain; **falta testar num Mac**)
- [x] B3 / B4 start screen com fallback + navegação validada
- [x] B7 import JVM removido do sample
- [x] B8 Gradle 9: Kotlin atualizado para 2.5.0 + migração para AGP 9 (ver abaixo)
- [x] B5 ordem dos modifiers no ScreenRenderer
- [x] P1 / P2 dependências estáveis e mais leves (navigation 2.10.0, material-icons-core)
- [ ] Reescrever o README

### Infraestrutura da v2
- [x] `CipoFlowDelegate` (`onAction` → Boolean, `onSubmit` suspend) + `Action.Custom` / `Action.Submit`
- [x] Estado de formulário: `ScreenState` por tela (rememberSaveable), validação de `isRequired`, `SubmitResult` com `fieldErrors`
- [x] `FormScreen` com seções (`formScreen { section { fields { } } }`)
- [ ] Validações extras (regex, tamanho mínimo, validador customizado por campo)
- [x] `ListScreen` com cards, paginação infinita, pull-to-refresh, estados vazio/erro/retry (`delegate.loadPage`)
- [x] Layout de tabela na `ListScreen` (`table { column(...) }` + `ListItem.cells`, cabeçalho fixo, rolagem horizontal)
- [x] `SettingsScreen` (grupos com campos + `linkRow`/`infoRow`; salva a cada mudança via `onSettingChanged`, reverte se o app recusar)
- [ ] Registro de componentes customizados (componente aberto + renderer plugável)
- [ ] `explicitApi()` + binary-compatibility-validator
- [x] Testes da DSL em `cipoflow-core/commonTest`
- ~~(Opcional) `kotlinx.serialization` para telas vindas de JSON~~ fora do escopo
- [ ] Sample rodando no iOS (alvos iOS + projeto `iosApp`)

### Componentes novos (candidatos)
- [ ] `Card` independente (hoje só a `Section` vira Card), clicável e com ação
- [ ] `Row` / `Column` / `Box` (layout: hoje tudo é uma coluna vertical)
- [ ] `Divider`
- [ ] `Icon` / `IconButton`
- [x] `Checkbox`, `Switch`, `RadioGroup`, `Select` (interface `FormField`, valores String no `ScreenState`)
- [x] `DatePicker` de verdade para o `InputType.Date` (`DatePickerDialog` + `DateText`, sem kotlinx-datetime)
- [x] `List`/`LazyColumn` para listas longas (resolvido pela `ListScreen`)
- [ ] `Chip`, `Badge`, `ProgressIndicator`, `TabRow`, `BottomNavigation`
- [ ] Variantes e estilos para `Text` (estilo tipográfico, cor, alinhamento) e `Button` (filled/outlined/text, enabled, ícone)

---

## 🗺️ Plano de telas da v2 (definido em 2026-12-22)

### Módulo de rede? Não, por enquanto
HTTP fica com o app, dentro do `CipoFlowDelegate`. Motivos:
- Uma lib de rede genérica teria que **converter as respostas** (JSON → itens). Como o parse de JSON está fora do escopo, ela não tem como saber o formato da API do app.
- O app quase sempre já tem cliente HTTP, autenticação, interceptors e tratamento de erro próprios. A lib duplicaria isso, ou entraria em conflito.
- O core continua sem dependências, e o compose não ganha Ktor (hoje o Ktor só entra no iosMain, para as imagens).
- Se surgir demanda, um `cipoflow-network` **opcional** pode oferecer um delegate pronto com Ktor, que recebe funções de mapeamento do app. Ele depende só do core, sem mexer nas outras libs.

### `ListScreen`: carregamento de itens em lista (cards ou tabela)
- Modelo (dados puros): `ListScreen(id, title, layout: Cards | Table(columns), emptyMessage, pageSize, onItemClick: Action?)`.
- Item genérico: `ListItem(id, title, subtitle?, imageUrl?, trailing?, cells: List<String>, action: Action?)`. Os cards usam título, imagem e subtítulo; a tabela usa as `cells`, na ordem das colunas.
- Dados: `suspend fun CipoFlowDelegate.loadPage(listId, page, query?): ListPage(items, hasMore)`. A lib cuida dos estados de loading, vazio, erro com "tentar de novo", paginação infinita e pull-to-refresh.
- `LazyColumn` no lugar da `Column` com scroll (o Scaffold atual rola a tela inteira, então essa tela precisa de um corpo próprio).
- O clique no item dispara `item.action` ou `onItemClick` com `Action.Custom("item_click", mapOf("id" to ...))`.

### `FormScreen` (feito) e próximos campos
- Já há seções, obrigatórios, envio pelo delegate, erros por campo, loading no botão e `onSuccess`.
- Próximos campos: `Checkbox`, `Switch`, `Select/Dropdown`, `RadioGroup`, `DatePicker` (todos guardam o valor como String no `ScreenState`).
- Valores iniciais vindos do app (edição): `suspend fun CipoFlowDelegate.loadForm(formId): FormData?`.

### `SettingsScreen`: tela de configurações
- Modelo: `SettingsScreen(id, title, groups: List<SettingsGroup(title, items)>)`.
- Itens: `SwitchSetting(key, title, summary?)`, `SelectSetting(key, title, options)`, `NavigationSetting(title, action)`, `InfoSetting(title, value)`.
- Persistência fica com o app: `CipoFlowDelegate.loadSettings(): Map<String, String>` + `onSettingChanged(key, value)`. A lib não escolhe entre DataStore, NSUserDefaults etc.

### Ordem sugerida
1. `ListScreen` com layout de cards + paginação (é o que mais exige infraestrutura nova: estados de carregamento e LazyColumn).
2. Layout de tabela na `ListScreen`.
3. Campos novos de formulário (Checkbox, Switch, Select), que também servem de base para a `SettingsScreen`.
4. `SettingsScreen`.
