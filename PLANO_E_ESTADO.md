# Plano e Estado — Informativos MVX (InformativoMVX-Gibi)

> Documento de continuidade: registra o **estado** do app e o **plano** das próximas mudanças.
> Projeto: `informativomvx-gibi` (app Android "Informativos MVX", pacote `com.example.defsadigital`).
> Versão: 1.0 — 07/12/2026 · Sessão: OpenCode.
> Complementa (e substitui, para o estado atual) o `DESENVOLVIMENTO_MUNDIVOX.md` da fase anterior da trilha.

---

## 1. Estado atual (07/12/2026)

### 1.1 Produto

App offline de integração/reintegração em Segurança da Informação da Mundivox, com login MVP
(`seguranca@mvx.com` / senha `admin`) e trilha guiada.

### 1.2 O que já está pronto

- **Trilha sequencial com 17 temas** (`trilha_integracao.json`): 16 temas de conteúdo + o
  **gibi como tema 17 (final)**. Cada tema de conteúdo tem 2 questões; o gibi tem 1 (o
  exercício do Pix). Total: **33 questões**, 4 tentativas por questão, aprovação com **70%**
  (mínimo **24 acertos**).
- **Gibi dentro da trilha**: ao chegar no tema 17, a história "A ligação das 8h47" abre em
  WebView na tela da trilha (`TrilhaFragment` + `GibiTrilhaBridge`). O exercício do Pix é
  validado pela engine da trilha via ponte JS↔Kotlin (`AndroidGibi`): cada resposta conta como
  tentativa; após 4 erros a resposta correta é revelada e as alternativas travam; ao encerrar,
  aparece o botão **"Ver resultado da trilha"**, que leva à tela de resultado e ao certificado.
- **Gibi sem excessos**: barra superior Cena/Texto removida (texto integral legível, nada atrás
  dos botões Anterior/Próxima) e **créditos removidos** de todas as páginas do gibi.
- **Sem acessos soltos ao gibi**: item do menu lateral e ação "Ler o gibi" da home removidos;
  `GibiFragment`/`fragment_gibi.xml`/destino `nav_gibi` excluídos.
- **Certificado**: emitido após aprovação (nome + CPF válido obrigatórios). Carga e nota
  dinâmicas (**17 temas / 33 questões**) na tela e no PDF (FileProvider + compartilhamento).
- **Texto-guia da home** atualizado para refletir os 17 temas e o gibi no tema final.

### 1.3 Alterações preparadas na cópia de trabalho

- Seleção local de matérias por tentativa, protegida pela senha existente.
- Certificado com matérias na tela e em segunda página do PDF, com recuperação de
  registros anteriores.
- A aplicação à pasta original aguarda acesso ao repositório. Um APK separado de
  teste foi compilado e instalado no emulador com configuração temporária de build.

### 1.3 Qualidade

- Testes unitários (JVM): engine da trilha, validação da config real (17/33/24), CPF — **passando**.
- E2E no emulador (`emulator-5554`): fluxo completo trilha → gibi tema 17 → resposta validada
  (2 tentativas, acerto) → resultado 33/33 APTO → certificado emitido — **validado**.
- Estado do emulador: progresso de **teste** semeado (16 temas concluídos + gibi respondido).
  Para zerar: "Reiniciar trilha" na home (mantém certificado emitido) ou `adb shell pm clear
  com.example.defsadigital`.

### 1.4 Git

- Branch `main`; baseline `4097ab3` (tag `baseline-2026-12-07`).
- Este commit registra todo o estado descrito acima **antes** das próximas mudanças.
- **Fork publicado em 07/12/2026**: remote `origin` =
  `https://github.com/Elizeu7GG/informativomvx.git`, branch `main` no commit `2706211`
  (o histórico local substituiu os uploads antigos do fork; o PR #1 para
  `AlissonK22/informativomvx` já estava fechado). Autor dos novos commits: `Elizeu7GG`.

---

### 1.5 Estado após as entregas de perfis e Marco Civil (07/12/2026, fim do dia)

- Trilha completa com **18 temas e 36 questões** (Marco Civil é o tema 17, com 3 questões;
  o gibi é o tema 18, com 1): aprovação com 70% = **26 acertos**. `TEMAS_ESPERADOS = 18`.
- **Perfis no mesmo aparelho**: administrador (`seguranca@mvx.com`/`admin`) cadastra pessoas
  (nome + senha), escolhe/edita as matérias da prova e redefine a senha; cada colaborador vê
  **apenas** as matérias atribuídas (trilha, home e certificado filtrados) e troca a própria
  senha. Progresso isolado por usuário (`trilha_progresso_usuario_<id>`); o admin mantém a
  demonstração da trilha completa.
- Banco SQLite `mvx.db` (senhas em hash, certificados emitidos, usuários) e certificado com
  somente as matérias da pessoa.
- **Validado no emulador nesta data** (conta fictícia "Maria", 1 matéria):
  - cabeçalho **"Tema 1 de 1 · 0 de 1 temas concluídos"**, só Marco Civil na tela;
  - 3 questões respondidas (3/3, APTO), resultado "1 de 1 temas" e certificado com
    "1 temas / 3 questões" e "Conteúdo estudado: • Marco Civil da Internet";
  - edição da prova (1 → 2 matérias → 1) refletida na home/trilha, com aviso de reinício e
    certificado anterior preservado;
  - troca de senha pelo próprio usuário e redefinição pelo admin, com login pela senha nova.
  - O relato "Tema 1 de 18" **não reproduziu** nesta build: a tela com 18 temas é a
    demonstração do administrador; o print anterior veio de build antiga/outro ambiente.

---

## 2. Plano (próximas mudanças — solicitadas em 07/12/2026)

### 2.1 Certificado: e-mail abaixo do código

Mover a linha "E-mail: seguranca@mvx.com" de baixo do nome para **abaixo de "Código: ..."**,
tanto no certificado em tela (`fragment_certificado.xml`) quanto no PDF (`CertificadoPdf.kt`).
Sob o nome ficam apenas nome e CPF.

### 2.2 Trocar a senha de acesso quando quiser

- Novo item **"Alterar senha"** no menu lateral (disponível a qualquer momento logado).
- Diálogo com: senha atual, nova senha e confirmação (com validação).
- A senha passa a ser salva no aparelho (SharedPreferences, padrão `admin`); o e-mail continua
  fixo (`seguranca@mvx.com`).
- Premissa registrada: senha em texto simples por ora (MVP offline); futuro: hash + autenticação
  real.

### 2.3 Regra de trabalho (do proprietário)

**Antes de qualquer mudança**: commit no git do estado atual + atualização deste documento
(plano e estado). Ao concluir, registrar na seção 3.

### 2.4 Banco de dados local (SQLite): senha em hash + certificados emitidos

Solicitado em 07/12/2026. Três entregas:

1. **Banco de dados** — SQLite nativo (`SQLiteOpenHelper`, banco `mvx.db`). Sem Room/KSP:
   o projeto é offline/MVP e isso evita dependências e plugins novos no build.
2. **Duas tabelas**:
   - `senhas`: `email` (único), `hash`, `atualizada_em`.
   - `certificados_emitidos`: **somente** `codigo` (único), `nome`, `data` e `temas`
     (títulos dos 17 temas, separados por "; ") — sem CPF nem percentual, a pedido do
     proprietário. O registro acontece no momento da emissão (`TrilhaFragment.emitirCertificado`).
3. **Senhas em hash** — nunca em texto simples: HMAC-SHA256 iterado (10 mil rodadas) com
   salt aleatório de 16 bytes por senha; formato `iteracoes:salt(hex):hash(hex)`.
   - `Credenciais` valida contra o hash (`confere`) e grava hash (`alterar`).
   - Migração automática: se existir senha em texto simples do SharedPreferences antigo
     (`acesso.xml`), ela é transformada em hash no banco e o valor antigo é apagado.
   - Sem linha no banco, a senha padrão `admin` é semeada já com hash.
   - Testes unitários do hash em JVM pura (`HashSenhaTest`).

---

### 2.5 Matérias da avaliação e verso do certificado

Na preparação de uma nova trilha neste aparelho, o responsável confirmará a senha
e selecionará ao menos um tema. A seleção será persistida junto com a tentativa.
Tentativas anteriores sem seleção explícita continuarão com os 17 temas. A nota e
o limite de aprovação considerarão apenas as questões dos temas selecionados.

O certificado guardará os títulos dos temas na emissão e os apresentará no verso
do PDF e na tela. Para certificados antigos, serão usados os títulos do registro
existente ou a configuração anterior. Uma nova tentativa preservará o certificado
anterior até nova emissão. O aplicativo mantém um único login e progresso local.

---

### 2.6 Perfis e avaliações por pessoa

O administrador entra com as credenciais existentes, cadastra pessoas com nome e
senha e atribui os temas de cada avaliação. Cada colaborador entra com seu nome e
senha e tem acesso à própria avaliação e certificado. O progresso é independente.
O administrador poderá demonstrar toda a trilha em um progresso separado.
Cada usuário poderá alterar a própria senha, confirmando a senha atual. O
administrador poderá redefinir a senha inicial quando necessário.

Os dados e as contas desta etapa ficam no próprio aparelho, conforme confirmado
pelo proprietário, sem sincronização entre aparelhos. Os dados antigos de administrador serão preservados. A implementação
deverá permitir troca de usuário e manter os temas do certificado após a emissão.

---

### 2.7 Marco Civil da Internet

Adicionar tópico compacto sobre a Lei nº 12.965/2014, com três questões e
feedback, verificadas na legislação. Incluí-lo na escolha de avaliações,
demonstração e certificado. A interface da trilha deve exibir três questões
sequenciais quando o tema as exigir. Preservar os progressos e certificados
anteriores. A trilha completa terá 18 temas e 36 questões.

### 2.8 Forçar tema claro (correção do modo escuro)

Relatado em celular real (08/12/2026): com o aparelho em modo escuro, a trilha e o
certificado mostram **letra branca sobre fundo claro** (ilegível). Causa: tema
`DayNight` + `values-night/themes.xml` clareando os textos, enquanto os layouts
mantêm fundos claros fixos (`trilha_fundo`, branco no login).

**Decisão (opção A do proprietário)**: forçar o modo claro no app com
`AppCompatDelegate.setDefaultNightMode(MODE_NIGHT_NO)` na classe `Application`
(`App.kt`) registrada no manifest. O desenho do app é claro; suporte a escuro fica
para uma fase futura.

Validação prevista: emulador em modo noite (`adb shell cmd uimode night yes`) nas
telas trilha, home e certificado; confirmação da legibilidade e retorno ao claro.

### 2.9 Vídeo de encerramento no fim das provas

Solicitado em 10/12/2026: exibir o vídeo institucional
(`Mundivox 2026.mp4`, 121 MB) no fim das provas, na tela de resultado da trilha.

Implementação: o arquivo entra no app em `res/raw` (`mundivox_2026.mp4`), tocado
por uma nova `VideoActivity` com `VideoView`, controles do sistema e botão de
fechar. Na tela de resultado (`card_resultado` de `fragment_trilha.xml`) aparece o
botão **“Assistir vídeo de encerramento”** sempre que o resultado é exibido. O
APK cresce para ~150 MB: o vídeo fica dentro do app, sem servidor e sem rede.

---

## 3. Registro de alterações

- **07/12/2026** — Estado da seção 1 registrado em commit; documento criado.
- **07/12/2026** — Itens 2.1 e 2.2 implementados e validados no emulador:
  - **2.1 Certificado**: e-mail movido para baixo do código (tela: `fragment_certificado.xml`;
    PDF: `CertificadoPdf.kt`). Sob o nome ficam apenas nome e CPF. PDF gerado e compartilhado
    sem erros ("Compartilhar PDF" → seletor de compartilhamento OK).
  - **2.2 Trocar senha**: novo item **"Alterar senha"** no menu lateral + `Credenciais`
    (SharedPreferences `acesso.xml`, padrão `admin`); `LoginActivity` valida contra a senha
    salva. Validações testadas: senha atual incorreta → erro no campo; nova < 4 caracteres;
    confirmação divergente; sucesso → snackbar "Senha alterada com sucesso.". Ciclo completo
    testado: admin → teste123 → login com senha antiga falha ("E-mail ou senha incorretos.") →
    login com nova OK → reversão para admin OK. Senha do emulador devolvida ao padrão `admin`.
  - Testes unitários e build: passando.
- **07/12/2026** — Item 2.4 implementado e validado no emulador:
  - Banco SQLite `mvx.db` criado (`db/MvxDb.kt`) com as tabelas `senhas` e
    `certificados_emitidos` (apenas codigo, nome, data e temas).
  - Senha em hash (`db/HashSenha.kt`, HMAC-SHA256 iterado + salt); `Credenciais`
    confere/altera via `db/SenhasRepository.kt`; migração da senha em texto
    simples do `acesso.xml` testada (valor antigo apagado após migrar).
  - Registro do certificado na emissão (`TrilhaFragment.registrarCertificadoNoBanco`).
  - E2E: login com hash OK (admin → teste123 → admin, texto simples ausente do
    banco); emissão de certificado gravou codigo/nome/data/temas no banco.
  - Testes unitários (`HashSenhaTest`, 6 casos) e build: passando.
- **07/12/2026** - Itens 2.5 preparados em cópia do projeto. Compilação Kotlin e
  22 testes JVM de trilha/CPF passaram. Build completo bloqueado pelo JDK 17
  inacessível à sessão e incompatibilidade do JDK 25 disponível com o ambiente.
  Não houve teste de interface em emulador nesta sessão. A pasta original recusou
  gravação e precisa receber as alterações após acesso ser restabelecido.

- **07/12/2026** - Perfis locais implementados. Administrador cadastra nome, senha
  e temas de cada usuário, pode alterar a prova ou redefinir a senha e visualizar
  todas as questões. Usuários entram com nome e senha, podem alterar a própria
  senha e acessam apenas sua trilha. A migração SQLite 1→2 preserva as tabelas
  existentes e cria a tabela de usuários; cada usuário possui progresso isolado.
  No emulador foi criada a conta de exemplo Teste Exemplo, trocada a senha,
  confirmada a recusa da antiga e o acesso com a nova. Prova de duas matérias
  concluída com 4/4, certificado emitido, conteúdo exibido e PDF de duas páginas
  verificado. A conta e o certificado são dados fictícios de teste.
  O APK de teste usa identificador separado para preservar o app instalado.

- **07/12/2026** - Marco Civil da Internet adicionado à trilha antes do gibi,
  com conteúdo compacto e três perguntas sobre direitos, registros de conexão
  e registros de acesso a aplicações. Fontes: Lei nº 12.965/2014, artigos
  3º, 5º, 7º, 9º, 10, 13 e 14
  (https://www.planalto.gov.br/ccivil_03/_ato2011-2014/2014/lei/l12965.htm).
  A trilha completa tem 18 temas e 36 questões, mínimo de 26 acertos.
  Prova de usuário específico preserva as matérias atribuídas.
  Validação: 27 testes JVM e APK debug compilado; no emulador o administrador
  cadastrou usuário de teste com Marco Civil, e o usuário concluiu as três
  questões e emitiu certificado com o novo tema. Foi criado o usuário fictício
  Teste Marco para essa verificação.

- **07/12/2026** - Validação de fechamento do relato "colaborador com 1 matéria vê 18":
  a build atual (HEAD `955473e`) **não reproduz o problema**. Com a conta fictícia
  "Maria" (somente Marco Civil): home "0 de 1", trilha "Tema 1 de 1 · 0 de 1",
  conteúdo/questões só de Marco Civil, resultado "1 de 1 temas", 3/3 APTO e
  certificado "1 temas / 3 questões" com "Conteúdo estudado: • Marco Civil da Internet".
  O print "Tema 1 de 18" corresponde à demonstração do administrador (trilha completa)
  ou a build antiga do outro ambiente; nenhuma alteração de código foi necessária.
  Também testados e aprovados: editar prova de usuário (1→2→1 matérias, com reinício
  e preservação do certificado), redefinir senha pelo admin, trocar a própria senha
  e as 3 questões do Marco Civil. Testes JVM e build seguem passando (caches Gradle
  limpos; o ClassNotFoundException anterior era lixo de cache do caminho antigo X:).

- **07/12/2026** - Publicação no GitHub: `origin` configurado para
  `https://github.com/Elizeu7GG/informativomvx.git` e `main` enviada com
  `--force-with-lease` (commit `2706211`), substituindo o histórico de uploads do fork.
  O PR #1 do fork para `AlissonK22/informativomvx` já estava fechado, então não foi afetado.
  Autenticação via Git Credential Manager; autor dos novos commits `Elizeu7GG
  <145924323+Elizeu7GG@users.noreply.github.com>`. Verificado: `git ls-remote origin main`
  = `git rev-parse HEAD`.

- **08/12/2026** - Item 2.8 implementado: `App.kt` (Application) chama
  `AppCompatDelegate.setDefaultNightMode(MODE_NIGHT_NO)` e foi registrada no
  `AndroidManifest.xml` (`android:name=".App"`). Validado no emulador com o sistema
  em modo noite (`cmd uimode night yes`): home, trilha (conteúdo e questões),
  resultado e certificado exibem texto escuro sobre fundo claro — legíveis; o
  cenário relatado em celular real (letra branca sobre fundo claro) não ocorre mais.
  Emulador devolvido ao modo claro. Testes unitários e build: passando.

- **10/12/2026** - Item 2.9 implementado: o vídeo institucional entrou no app em
  `app/src/main/res/raw/mundivox_2026.mp4` (121 MB, dentro do APK — sem servidor);
  nova `VideoActivity` com `VideoView`, controles do sistema e botão “Fechar”;
  botão **“Assistir vídeo de encerramento”** no cartão de resultado
  (`fragment_trilha.xml`), visível sempre que o resultado é exibido. Validado no
  emulador (Maria, trilha concluída): resultado mostra o botão, o vídeo toca e
  “Fechar” devolve ao resultado; telas anteriores seguem intactas. APK final
  ~152,7 MB. Build e testes unitários passando (os testes JVM rodam pelo caminho
  `X:`; no caminho `D:` o Gradle reage com `ClassNotFoundException` de cache —
  mesmo artefato de ambiente já registrado em 07/12).
  Observação de publicação: o GitHub rejeita pushes com arquivo acima de 100 MB
  por arquivo (o vídeo tem 121 MB), então o `mundivox_2026.mp4` ficou fora do git
  via `.gitignore` e é distribuído junto com o APK; o clone do fork traz o
  código e a UI do vídeo, bastando recolocar o arquivo em `res/raw` para builds
  com vídeo. O commit local foi refeito sem o binário antes do push.

### Plano de 11/12/2026 — publicação do vídeo no fork

O proprietário solicitou publicar o projeto e o vídeo institucional no fork. A árvore original está no commit b4c508d. A tentativa anterior com Git LFS em uma cópia temporária foi recusada pelo GitHub para este fork público; os commits dessa tentativa foram preservados na branch local `main` da cópia.

Plano: em uma nova branch da cópia temporária baseada em b4c508d, armazenar o vídeo em partes menores que o limite de arquivo do GitHub, incluir um script que reconstrua o MP4 e valide seu SHA-256, atualizar as instruções e publicar o histórico resultante em `origin/main` sem forçar. Verificar a reconstrução e registrar se o envio remoto foi concluído.

- **11/12/2026** — Vídeo separado em três arquivos de 47.185.920, 47.185.920 e 32.521.482 bytes, todos abaixo do limite de 100 MB por arquivo. O script `reconstruir-video.ps1` reconstrói o MP4 e confere o SHA-256 `1814c7cb890cd89a96a5f296aa8166e372eb032fe98a264bfa1fb2e81675fd4c`. Reconstrução e segunda execução verificadas na cópia temporária. Publicação pendente; a sessão não tem conexão direta com GitHub nem permissão de gravação na pasta original.
