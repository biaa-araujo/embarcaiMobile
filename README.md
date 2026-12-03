# Embarcaí Android

Aplicativo Android nativo, em Java, dos alertas colaborativos de ônibus do Embarcaí na Região Metropolitana do Recife. O passageiro consulta uma linha, vê o que outras pessoas avisaram nas últimas duas horas e pode registrar trânsito, alagamento, bloqueio ou acidente, com foto do trajeto.

Este repositório tem o aplicativo e a API. Não há site aqui. A versão web fica em https://embarcai-recife.onrender.com. A API Spring Boot está em `server/`. O plano de testes e a LGPD estão em `docs/`.

## Como o projeto funciona

O aplicativo não guarda as linhas nem as ocorrências. Cada tela chama a API por HTTP. A API lê e grava no PostgreSQL e devolve JSON. A sessão do passageiro é um token JWT, guardado só no celular.

Sem configuração extra, o app usa a API publicada em https://embarcai-api.onrender.com. Se o endereço compilado no app for vazio, `localhost` ou `10.0.2.2`, o código troca esse endereço pelo do Render. A primeira consulta pode demorar enquanto o serviço acorda.

### O que acontece na prática

1. Na tela inicial, a pessoa digita o número da linha. O app consulta `GET /api/linhas` e mostra sugestões. O botão "Linhas próximas de mim" pede o GPS e manda latitude e longitude; a API ordena as linhas pela distância até a origem ou o destino mais perto.
2. Ao abrir uma linha, o app busca `GET /api/linhas/{codigo}`. A tela mostra origem, destino, o mapa do trajeto no OpenStreetMap, as ocorrências ainda ativas e as fotos. A cada 30 segundos a tela atualiza.
3. A previsão vem de `GET /api/ia/linhas/{codigo}/previsao`. As linhas alternativas vêm de `GET /api/ia/linhas/{codigo}/alternativas`. Tocar numa alternativa abre essa outra linha.
4. "Informar ocorrência" exige login. A pessoa escolhe o tipo, escreve o que viu e pode anexar uma foto. Enquanto escreve, o app envia o texto para `POST /api/ia/classificar`. Se a confiança passa de 55%, a tela sugere o tipo. O envio é `POST /api/linhas/{codigo}/relatos`. Se houver foto, o JPEG vai em seguida para `POST /api/relatos/{id}/foto`.
5. Outra pessoa logada pode confirmar a ocorrência. O autor já conta como a primeira confirmação e não confirma de novo.
6. O QR Code é gerado no próprio celular, com o endereço `embarcai://linha/{codigo}`. A câmera do telefone lê esse código e o Android abre o Embarcaí direto na linha. O app não tem um leitor de QR por dentro.
7. O assistente manda a pergunta para `POST /api/ia/assistente`. Ele reconhece a intenção, o número da linha e a hora citados, e responde com os dados que já estão no sistema.
8. Quem não acha a linha pede o cadastro. Um administrador aprova ou recusa. A área da equipe também cadastra linha e abre o QR Code.

### Regras que a API aplica

- Uma ocorrência sai da lista ativa depois de 2 horas. A linha fica "Trajeto tranquilo" quando não há alerta nessa janela, e "Atenção no trajeto" quando há.
- A mesma pessoa não repete o mesmo tipo na mesma linha antes de 30 minutos.
- Alagamento só vira "Confirmado pela comunidade" com 5 confirmações de pessoas diferentes. Os outros tipos continuam "Não confirmado".
- Relato, confirmação, foto e pedido de linha exigem login. Criar linha e moderar pedidos exigem papel de administrador.
- Login, relato e pedido de linha aceitam no máximo 8 envios em 10 minutos por cliente.
- A foto é JPEG ou PNG, de até 2,5 MB, e só quem criou a ocorrência pode enviá-la. O arquivo fica no servidor; a leitura da imagem é pública.
- A senha é gravada com BCrypt. Apagar a conta remove o usuário. O alerta permanece na linha e o autor passa a aparecer como "Passageiro".

### Inteligência artificial

Tudo roda dentro da API, sem serviço externo de modelo.

- O classificador é um Naive Bayes treinado com um corpus de frases e, depois, com os relatos já gravados. Ele sugere o tipo da ocorrência, não uma nota de gravidade.
- A previsão de risco combina o horário de Recife, o dia da semana, o histórico de 28 dias da linha e os alertas ainda ativos. O resultado é uma chance de problema agora e nas próximas 4 horas.
- As alternativas comparam origem e destino das outras linhas e ordenam pela semelhança do trajeto e pelo risco menor.
- O assistente é outro Naive Bayes, treinado para reconhecer a intenção da pergunta, e então consulta linha, previsão ou alternativas.

## O que o app faz

- Consulta de linha pelo número, com sugestões enquanto a pessoa digita
- Linhas próximas, pelo GPS
- Ocorrências com foto, confirmação e previsão
- Sugestão automática do tipo: trânsito, alagamento, bloqueio ou acidente
- Mapa do trajeto
- QR Code `embarcai://linha/{codigo}`
- Assistente, previsão e linhas alternativas
- Cadastro com consentimento, consulta dos dados e exclusão da conta
- Pedido de linha nova
- Área da equipe: pedidos, cadastro de linha e QR Code

## Tecnologias

- Android: Java 17, SDK com minSdk 26, Material 3, telas em XML, HTTP com `HttpURLConnection`, GPS com `LocationManager`, QR com ZXing
- API: Java 21, Spring Boot 3.3.4, Spring Security com JWT, PostgreSQL, JPA
- Banco local: Docker Compose com PostgreSQL 16, usuário, senha e banco `linhaviva`, porta 5432

## Estrutura

```text
embarcaiMobile/
├── app/                    # aplicativo Android
│   └── src/main/java/br/com/embarcai/
│       ├── data/           # Api, Localizador, modelos e sessão
│       ├── ui/             # telas
│       └── util/           # tempo relativo, foto e imagem do QR
├── server/                 # API, regras, IA e testes
├── docs/                   # plano de testes, LGPD e evidências
└── docker-compose.yml
```

## Como testar

É preciso o Android Studio, que baixa o SDK. Para subir a API desta pasta, também é preciso Java 21 e Docker.

### Pelo emulador, usando a API do Render

```bash
git clone https://github.com/biaa-araujo/embarcaiMobile.git
cd embarcaiMobile
```

Abra a pasta no Android Studio, espere o Gradle sincronizar, crie um dispositivo no Device Manager e aperte Run. O app já fala com https://embarcai-api.onrender.com.

Consulte a linha `020` (Barra de Jangada / Rio Doce). Contas criadas na carga inicial:

- Administrador: `admin@embarcai.com` / `admin123`
- Passageira: `maria@embarcai.com` / `123456`

Dá para informar uma ocorrência, confirmar a de outra pessoa, ver o QR Code, abrir uma linha alternativa, usar o assistente e a tela de Privacidade.

O emulador não tem GPS próprio. Para "Linhas próximas de mim" e para o ponto da ocorrência, abra os três pontinhos do painel, vá em Location, escolha um lugar e envie. Na ocorrência, toque na linha da localização para buscar de novo. O nome do lugar é o endereço daquele ponto, não um texto fixo do app.

### Pela API deste repositório

```bash
docker compose up -d
mvn -f server/pom.xml spring-boot:run
```

A API fica em http://localhost:8080. No `local.properties` da raiz, use o IP do computador na rede. `localhost` e `10.0.2.2` são trocados pelo Render.

```properties
embarcai.api.url=http://192.168.0.10:8080
```

Troque `192.168.0.10` pelo IPv4 da máquina. Sincronize o Gradle e rode de novo. O endereço entra no app na compilação. No banco vazio, a API cria as linhas de demonstração, inclusive a `020`, e as duas contas acima.

No celular, o aparelho e o computador precisam estar na mesma rede Wi-Fi, com essa mesma propriedade. Para gerar um APK, use Build, Build APK(s), depois de definir a URL. O arquivo sai em `app/build/outputs/apk/debug/app-debug.apk`. Ele não vai no Git e não abre no iPhone.

## Testes automatizados

```bash
./gradlew test
mvn -f server/pom.xml test
```

No Windows, o teste do app é `gradlew.bat test`. O `./gradlew test` cobre o tempo relativo no Android. O Maven cobre as regras, o classificador, a previsão, o recomendador e a API com banco em memória. O plano e as evidências estão em [docs/plano-de-testes.md](docs/plano-de-testes.md).

## Segurança e LGPD

O que é coletado, para quê e por quanto tempo está em [docs/seguranca-e-lgpd.md](docs/seguranca-e-lgpd.md). No app, a tela fica em Privacidade.

A conta só nasce se a pessoa aceitar o tratamento. Nome, e-mail e a data desse aceite identificam a conta. A senha não volta na API. A localização só é lida com permissão, para ordenar linhas próximas e para marcar o ponto do alerta, e não fica em segundo plano. O alerta público mostra o tipo, a mensagem e o nome de quem avisou, e sai da lista ativa em 2 horas.

## Equipe
- Arthur Alisson Silva Gomes de Lima / RA: 157263
- Alessandra Khawanne Lima Feitosa / RA: 157389
- Beatriz de Castro Medeiros / RA: 157707
- Carlos Henrique dos Santos Silva / RA: 157866
- David Richard Oliveira da Silva / RA: 158177
- Gabriel Alves de Andrade / RA: 158100
- Mayara Beatriz da Luz Araújo / RA: 158192

## Professor
- Diogenes Matias Carvalho
