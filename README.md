# Portal de Conscientização em Segurança - Defesa Digital (Android)

Este projeto é um aplicativo nativo para Android que serve como um portal de treinamento e conscientização em Segurança da Informação. O aplicativo foi totalmente adaptado para o contexto de uma **operadora de Internet**, com conteúdo focado em políticas, conformidade e nos riscos específicos do setor.

O objetivo é fornecer aos colaboradores um guia de referência prático e uma ferramenta de aprendizado interativa para reforçar as políticas de segurança da empresa.

## ✨ Funcionalidades

* **Navegação Intuitiva:** Menu lateral (`Navigation Drawer`) com tópicos organizados em categorias.
* **Conteúdo Dinâmico:** Os textos do portal e as perguntas do quiz geral são carregados de arquivos `JSON` locais, permitindo fácil atualização sem alterar o código.
* **Conteúdo Especializado:** Os tópicos foram escritos com foco nos desafios de uma operadora de Internet, cobrindo:

  * Leis como LGPD e Marco Civil da Internet.
  * A Tríade da Segurança da Informação (CID).
  * Normas como a família ISO 27000.
  * Políticas de Uso Aceitável (PUA), Senhas, MFA, VPN, BYOD.
  * Ameaças como Phishing Direcionado (Spear Phishing), Ransomware e Engenharia Social.
  * Procedimentos de reporte de incidentes.
* **Quiz Interativo:** Um quiz com pontuação e feedback detalhado para cada resposta, ajudando a reforçar o aprendizado.
* **Interface Moderna:** Construído com Material Design 3, tema de cores personalizado, modo noturno e ícones vetoriais.
* **Tela de Abertura Profissional:** Uma `Splash Screen` que usa a API recomendada pelo Google, exibida enquanto o aplicativo carrega.

## 🛠️ Tecnologias Utilizadas

* **Linguagem:** **Kotlin** no aplicativo Android. O leitor do gibi usa HTML, CSS e JavaScript locais.
* **Arquitetura:** Single-Activity com **Navigation Component** e **Fragments**.
* **Interface Gráfica (UI):**

  * Android Views com **XML**.
  * **Material Design 3 Components**.
  * **View Binding** para acesso seguro às views.
* **Bibliotecas Principais:**

  * `AndroidX AppCompat` e `Fragment-KTX`.
  * `Navigation Component` para gerenciar o fluxo de telas.
  * `Glide` para carregamento e cache de imagens.
  * `Gson` para parsing de dados JSON.
  * `Core Splashscreen` para a tela de abertura.

## 🚀 Como Executar o Projeto

1. Para obter esta versão com o gibi e o vídeo, clone o fork:

&#x20;   ```bash
    git clone https://github.com/Elizeu7GG/informativomvx.git
    ```

2. Abra a pasta que contém `settings.gradle.kts` no **Android Studio** com suporte ao Android Gradle Plugin 8.9.1.
3. Aguarde o Gradle sincronizar todas as dependências do projeto.
4. Conecte um dispositivo físico ou inicie um Emulador Android (API 24 ou superior).
5. Clique no botão "Run 'app'" (o ícone de play verde ▶️).

## 📂 Estrutura de Arquivos

A estrutura do projeto segue o padrão recomendado para desenvolvimento Android:

```
app/
├── src/
│   ├── main/
│   │   ├── java/com/example/defsadigital/
│   │   │   ├── ContentRepository.kt    # Carrega e gerencia os dados do JSON
│   │   │   ├── MainActivity.kt         # Atividade principal que hospeda a navegação
│   │   │   └── ui/
│   │   │       ├── home/
│   │   │       │   └── ContentFragment.kt  # Fragmento que exibe o conteúdo
│   │   │       └── quiz/
│   │   │           └── QuizFragment.kt     # Fragmento que executa o quiz
│   │   ├── res/
│   │   │   ├── drawable/               # Ícones vetoriais e imagens
│   │   │   ├── layout/                 # Arquivos de layout XML
│   │   │   ├── menu/                   # XML do menu de navegação
│   │   │   ├── navigation/             # Gráfico de navegação (mobile\_navigation.xml)
│   │   │   └── values/                 # Cores, strings, temas
│   │   └── assets/
│   │       ├── conteudo.json           # Banco de dados de conteúdo
│   │       └── quiz.json               # Banco de dados do quiz
└── build.gradle.kts                    # Arquivos de build do Gradle
```

## 👨‍💻 Autores

- **Alisson Siqueira Silva** — desenvolvimento do aplicativo e coprodução desta edição do aplicativo.
- **[Elizeu (@Elizeu7GG)](https://github.com/Elizeu7GG)** — coprodução desta edição do aplicativo, autoria do gibi e desenvolvimento do módulo de leitura.

A edição do projeto para a Mundivox preserva os créditos do código-base a Thiago Cardoso Caetano e Alisson Siqueira Silva conforme `LICENSE.md`.

### História em quadrinhos

O gibi **A ligação das 8h47** é o tema final (tema 18) da Trilha de Integração e Reintegração e não tem mais acesso solto no app: ele é aberto dentro da trilha. O leitor funciona offline. As cinco cenas trazem balões em texto e quadros adaptados à tela, com navegação Anterior/Próxima. O app lembra a cena e a posição de leitura. O exercício do Pix no fim do gibi é validado pela engine da trilha (até 4 tentativas, como nas demais questões) e entra na pontuação final: ao concluir o tema, o colaborador vê o resultado da trilha e pode emitir o certificado. Ao concluir, o leitor pode salvar uma sugestão no aparelho.

### Vídeo de encerramento

O vídeo institucional está versionado em três partes na pasta `midia/video-encerramento`. Antes de compilar no Windows, na pasta do projeto execute:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\reconstruir-video.ps1
```

O script reúne as partes, verifica a integridade e cria `app/src/main/res/raw/mundivox_2026.mp4`. Caso já exista um vídeo diferente nesse caminho, ele interrompe o processo sem sobrescrevê-lo. O MP4 reconstruído fica fora do Git; as partes permanecem no repositório. O aplicativo inclui o vídeo no APK e permite assisti-lo offline pela tela de resultado da trilha.
## 📝 Licença

Este projeto está sob a licença MIT. Veja o arquivo `LICENSE.md` para mais detalhes.

\---

