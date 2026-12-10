# Bora!

Aplicativo Android para conferir o que levar ao sair de casa. O usuário escolhe uma lista pronta (trabalho, academia ou viagem) ou cria a sua, marca os itens e acompanha quantos já foram conferidos. Ao completar a lista aparece “Tudo conferido. Bora!”, e é possível desmarcar todos para repetir a conferência.

Toda a interface é feita em Jetpack Compose, sem layouts XML, em uma única Activity com Navigation 3.

## Pré-requisitos

- Android Studio Narwhal 3 Feature Drop (2025.1.3) ou mais recente
- JDK 17 a 21 (o JDK que vem com o Android Studio serve)
- Android SDK Platform 36 (o Android Studio oferece a instalação ao sincronizar)
- Aparelho ou emulador com Android 7.0 (API 24) ou superior

O projeto não usa chaves de API, senhas nem qualquer credencial, então não há `secrets.properties` para configurar. Mesmo assim o arquivo está no `.gitignore` caso seja necessário no futuro.

## Compilar e executar

### Pelo Android Studio

1. Abra a pasta do projeto em File > Open.
2. Aguarde a sincronização do Gradle.
3. Escolha um aparelho ou emulador e execute a configuração `app`.

### Pelo terminal

O Gradle precisa saber onde está o Android SDK. Ao abrir o projeto no Android Studio o arquivo `local.properties` é criado sozinho, e sem ele basta definir a variável `ANDROID_HOME` com o caminho do SDK.

Linux e macOS (o `chmod` só é necessário na primeira vez, caso o terminal responda “Permission denied”):

```bash
chmod +x gradlew
./gradlew :app:assembleDebug
```

```bash
./gradlew :app:installDebug
```

Windows (PowerShell ou Prompt de Comando):

```powershell
.\gradlew.bat :app:assembleDebug
```

```powershell
.\gradlew.bat :app:installDebug
```

O `installDebug` instala o app no aparelho conectado ou emulador aberto. O APK gerado fica em `app/build/outputs/apk/debug/app-debug.apk`.

Para rodar os testes e o lint, use `testDebugUnitTest` e `lintDebug` no lugar da tarefa acima (por exemplo `./gradlew :app:testDebugUnitTest :app:lintDebug`).

## Telas e fluxo

1. **Início**: mostra as listas prontas e as listas criadas pelo usuário em uma `LazyColumn`, com o botão “Nova lista”.
2. **Conferência**: mostra os itens da lista escolhida com caixas de marcação, contador de progresso e “Desmarcar todos”. Listas criadas pelo usuário podem ser excluídas aqui.
3. **Nova lista**: formulário com nome, descrição opcional e itens com observação opcional. Ao salvar, o app abre direto a conferência da nova lista.

## Arquitetura

```text
app/src/main/
  assets/checklists.json          # Listas prontas em JSON
  java/com/example/bora/
    MainActivity.kt               # Única Activity, chama setContent
    BoraApplication.kt            # Cria o repositório uma única vez
    model/Checklist.kt            # Data classes @Serializable
    data/ChecklistJson.kt         # Configuração do kotlinx.serialization
    data/ChecklistRepository.kt   # Leitura e escrita assíncronas das listas
    navigation/BoraNavigation.kt  # Destinos e NavDisplay (Navigation 3)
    ui/home/                      # HomeScreen + HomeViewModel
    ui/detail/                    # ChecklistDetailScreen + ChecklistDetailViewModel
    ui/newchecklist/              # NewChecklistScreen + NewChecklistViewModel
    ui/components/                # Telas de carregamento e mensagem reutilizáveis
    ui/theme/                     # Cores e tema Material 3
```

Cada tela tem uma função `Route`, que obtém o ViewModel e coleta o estado, e uma função `Screen`, que só recebe estado e eventos. Isso deixa as telas fáceis de pré-visualizar e testar.

**Navigation 3.** Os destinos (`HomeKey`, `ChecklistDetailKey`, `NewChecklistKey`) são classes `@Serializable` que implementam `NavKey`, e a pilha é criada com `rememberNavBackStack`, então ela sobrevive à rotação e à morte do processo. Navegar é adicionar ou remover itens da pilha. Para a conferência só o ID da lista é passado, nunca o objeto inteiro. O decorator `rememberViewModelStoreNavEntryDecorator` dá a cada destino seu próprio ViewModel, que é descartado quando o destino sai da pilha.

**ViewModel e estado.** Cada ViewModel expõe um `StateFlow` com o estado da tela, e a UI o coleta com `collectAsStateWithLifecycle`. As ações do usuário (marcar item, salvar, excluir, tentar de novo) chamam funções do ViewModel, que atualizam o estado. As marcações da conferência ficam no ViewModel, por isso sobrevivem à rotação e são descartadas ao sair da lista.

**Coroutines.** O `ChecklistRepository` lê o JSON dos assets e o arquivo com as listas do usuário, além de gravar as listas criadas ou excluídas. Todo acesso a arquivo roda em `Dispatchers.IO` com `withContext`, disparado pelos ViewModels em `viewModelScope`. Um `Mutex` impede que duas gravações aconteçam ao mesmo tempo, e a gravação usa um arquivo temporário renomeado no final para não corromper os dados se algo falhar.

**kotlinx.serialization.** As listas prontas vêm de `assets/checklists.json` e são desserializadas com `Json.decodeFromString`. As listas criadas pelo usuário são serializadas com `Json.encodeToString` e salvas em `custom_checklists.json` no armazenamento interno do app. O campo `isCustom` é `@Transient`, porque é definido pela origem da lista e não precisa ir para o arquivo. As chaves de navegação também são serializáveis.

**Valores opcionais.** `description` e `note` são `String?`. Campos em branco no formulário viram `null` com `ifEmpty { null }`, e na tela o texto só aparece quando existe (`?.takeIf { it.isNotBlank() }?.let { ... }`). A busca por ID devolve `Checklist?`, tratada com `?.let` e `?:` para mostrar “Lista não encontrada”.

### Estados das operações assíncronas

| Tela | Carregando | Erro | Vazio | Sucesso |
| --- | --- | --- | --- | --- |
| Início | Indicador “Carregando listas…” | Mensagem com “Tentar novamente” | Mensagem e botão para criar a primeira lista, ou aviso em “Minhas listas” | Listas na `LazyColumn` |
| Conferência | Indicador de carregamento | Mensagem com “Tentar novamente” e “Voltar” | “Lista não encontrada” com “Voltar” | Itens e progresso, e “Excluindo…” com snackbar se a exclusão falhar |
| Nova lista | Botão “Salvando…” desabilitado | Snackbar pedindo para tentar de novo | Validação de nome e de pelo menos um item | Abre a conferência da lista salva |

## Respostas às observações da avaliação parcial

- **Comandos do README.** Os comandos antigos eram só para Windows e o `gradlew` não tinha permissão de execução no repositório. Agora o `gradlew` está marcado como executável no Git, o README traz os comandos para Linux, macOS e Windows, e inclui o `chmod +x gradlew` caso a permissão se perca ao copiar o projeto.
- **Por que não RecyclerView na Home.** Na versão em Views as listas eram só três e foram infladas em um `LinearLayout`. Nesta versão a Home e as demais telas usam `LazyColumn`, que tem o mesmo papel do RecyclerView no Compose, compondo apenas os itens visíveis e usando `key` estável para cada lista.
- **Busca O(n) no `ChecklistMocks`.** O repositório agora guarda as listas em um `Map` indexado pelo ID (`associateByTo(LinkedHashMap())`), então `findById` é O(1). O `LinkedHashMap` mantém a ordem de exibição.

## Testes

- `ChecklistRepositoryTest`: desserialização com campos opcionais, busca por ID, persistência de listas criadas, exclusão e erro com JSON inválido.
- `AppFlowTest` (Robolectric + Compose UI Test): abre a `MainActivity` real e percorre as três telas, marcando itens, criando uma lista e excluindo-a.

## Dados sensíveis

O app não usa credenciais nem gera logs, então nada sensível vai para o repositório ou para o Logcat. O backup do Android está desligado, e as listas criadas ficam somente no armazenamento interno do aparelho.
