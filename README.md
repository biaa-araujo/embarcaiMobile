# Embarcaí Android

Aplicativo Android nativo, em Java, dos alertas colaborativos de ônibus do Embarcaí na Região Metropolitana do Recife.

A API Spring Boot está em `server/`. O plano de testes e a LGPD estão em `docs/`. A versão web fica em https://embarcai-recife.onrender.com.

## O que o app faz

- Consulta de linha pelo número, com sugestões enquanto a pessoa digita
- Linhas próximas, usando o GPS para ordenar pela distância
- Ocorrências com foto do trajeto, confirmação e previsão da IA
- Relato com classificação automática do tipo: trânsito, alagamento, bloqueio ou acidente
- Mapa do trajeto com OpenStreetMap
- QR Code da linha. O aplicativo mostra o código `embarcai://linha/{codigo}`; a câmera do celular lê e abre a linha
- Assistente, previsão de atraso e linhas alternativas
- Conta, cadastro com consentimento e exclusão dos dados
- Pedido de linha nova
- Área da equipe: pedidos, cadastro de linha e QR Code

## Como testar

O app abre no Android Studio. Sem configuração extra, ele usa a API em https://embarcai-api.onrender.com. A primeira consulta pode demorar enquanto o serviço no Render acorda.

### Pré-requisitos

- [Android Studio](https://developer.android.com/studio), que baixa o Android SDK
- Java 21, para subir a API desta pasta

### App no emulador

1. Clone o repositório:

```bash
git clone https://github.com/biaa-araujo/embarcaiMobile.git
cd embarcaiMobile
```

2. Abra a pasta no Android Studio e espere o Gradle sincronizar.
3. Crie ou escolha um dispositivo no Device Manager e aperte Run.

No app, consulte a linha `020`. Para entrar como administrador: `admin@embarcai.com` / `admin123`. Dá para informar uma ocorrência, ver o QR Code, abrir uma linha alternativa, usar o assistente e a tela de Privacidade.

O emulador não tem GPS próprio. Para “Linhas próximas de mim” e para o ponto da ocorrência, abra os três pontinhos do painel, vá em Location, escolha um lugar e envie. Na ocorrência, toque na linha da localização para buscar de novo.

### API local

Para usar o servidor deste repositório em vez do Render:

```bash
docker compose up -d
mvn -f server/pom.xml spring-boot:run
```

A API fica em http://localhost:8080. No `local.properties` da raiz, coloque o IP do computador na rede, não `localhost` nem `10.0.2.2`. Esses dois endereços são trocados pelo Render dentro do app.

```properties
embarcai.api.url=http://192.168.0.10:8080
```

Troque `192.168.0.10` pelo IPv4 da máquina. Sincronize o Gradle e rode de novo. O endereço entra no app na compilação.

No celular, o aparelho e o computador precisam estar na mesma rede Wi-Fi, com essa mesma propriedade. Para gerar um APK, use Build > Build APK(s) depois de definir a URL. O arquivo sai em `app/build/outputs/apk/debug/app-debug.apk`. Ele não vai no Git e não abre no iPhone.

## Testes automatizados

```bash
./gradlew test
mvn -f server/pom.xml test
```

No Windows, o teste do app é `gradlew.bat test`. O plano e as evidências da API estão em [docs/plano-de-testes.md](docs/plano-de-testes.md).

## Segurança e LGPD

O tratamento de dados está em [docs/seguranca-e-lgpd.md](docs/seguranca-e-lgpd.md). No app, a tela fica em Privacidade.
