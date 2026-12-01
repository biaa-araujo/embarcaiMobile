# Embarcaí Mobile — Mobilidade Urbana Colaborativa (Grande Recife)

Aplicativo Android nativo desenvolvido em **Java** para consulta em tempo real de linhas de ônibus, alertas colaborativos entre passageiros, previsão de atrasos com Inteligência Artificial e localização de linhas próximas na **Região Metropolitana do Recife (RMR)**.

O app se conecta à API REST **Java Spring Boot** hospedada em nuvem no **Render** (`https://embarcai-api.onrender.com`), compartilhando a mesma base de dados da versão web do projeto.

---

## Principais Funcionalidades

* **Consulta de Linhas & Busca Inteligente:** Pesquisa rápida por código ou nome da linha com sugestões instantâneas e solicitação de cadastro de novas linhas.
* **Linhas Próximas de Mim (Geolocalização):** Utiliza o GPS do aparelho (`LocationManager`) para ordenar as linhas mais próximas da localização atual do usuário e exibir a distância estimada em quilômetros.
* **Mapa Interativo do Trajeto:** Visualização da localização e área de cobertura da linha integrada via `WebView` com **OpenStreetMap**.
* **Alertas Colaborativos & Evidências Fotográficas:** Passageiros autenticados podem registrar relatos em tempo real (lotação, atraso, trânsito intenso, alagamento, desvio), anexar fotos do trajeto e confirmar relatos de outros usuários.
* **Assistente Virtual & Previsão por IA:**
  * Classificação automática da gravidade e categoria dos relatos via **Naive Bayes**.
  * Cálculo de risco de atraso por linha e horário.
  * Sugestão de linhas alternativas para o mesmo trajeto e chat interativo para dúvidas rápidas.
* **Integração via QR Code & Deep Links:** Leitura e compartilhamento de páginas diretas de linhas através do esquema `embarcai://linha/{codigo}`.
* **Privacidade e Conformidade com a LGPD:** Fluxo de cadastro com termo de consentimento explícito, visualização de dados pessoais (`/conta`) e opção de exclusão definitiva da conta e dados associados.

---

## Tecnologias Utilizadas

* **Mobile (Android Nativo):** Java 17, Android SDK, Material Design 3, `WebView` (OpenStreetMap), `HttpURLConnection` assíncrono com `ExecutorService`, `LocationManager` (GPS).
* **Backend & Inteligência Artificial:** Java 21, Spring Boot 3.3.4, Spring Security (JWT), PostgreSQL, ZXing (geração de QR Code), classificador Naive Bayes embarcado.
* **Infraestrutura & Deploy:** Render (API em produção), Docker & Docker Compose (ambiente local), JUnit / MockMvc.

---

## Estrutura do Repositório

```text
embarcaiMobile/
├── app/                              # Projeto Android nativo (Java)
│   └── src/main/
│       ├── java/br/com/embarcai/
│       │   ├── data/                 # Cliente HTTP (Api.java), GPS (Localizador.java), modelos e sessão JWT
│       │   └── ui/                   # Activities (Home, Linha, Relato, Assistente, Login, Conta, Admin, QR)
│       └── res/                      # Layouts XML, temas Material 3, strings e ícones
├── server/                           # Backend Spring Boot + PostgreSQL + IA
├── docs/                             # Documentação técnica e plano de testes
└── docker-compose.yml                # Orquestração local do banco PostgreSQL
