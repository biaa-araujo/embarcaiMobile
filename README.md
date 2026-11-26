# Embarcaí Android

Aplicativo Android nativo, em Java, dos alertas colaborativos de ônibus do Embarcaí na Região Metropolitana do Recife.

A API Spring Boot está em `server/`. O plano de testes e a documentação de LGPD estão em `docs/`.

## O que o app faz

- Consulta de linha pelo número
- Ocorrências com foto do trajeto, confirmação e previsão da IA
- Relato com classificação automática do tipo (trânsito, alagamento, bloqueio ou acidente)
- QR Code da linha: a câmera do celular lê o código e abre a linha no aplicativo
- Assistente
- Conta, cadastro com consentimento e exclusão dos dados
- Pedido de linha nova
- Área da equipe: pedidos, cadastro de linha e QR Code

## Como testar

O app abre no Android Studio, com a API deste repositório.

### Pré-requisitos

- [Android Studio](https://developer.android.com/studio), que baixa o Android SDK
- Java 21
- Docker, para o PostgreSQL

### Banco e API

```bash
git clone https://github.com/biaa-araujo/embarcaiMobile.git
cd embarcaiMobile
docker compose up -d
mvn -f server/pom.xml spring-boot:run
```

A API fica em http://localhost:8080.

### App no emulador

1. Abra a pasta do projeto no Android Studio e espere o Gradle sincronizar.
2. Crie ou escolha um dispositivo no Device Manager e aperte Run.
3. O emulador já usa `http://10.0.2.2:8080`, que é o computador visto de dentro do emulador. Não precisa configurar isso.

No app, consulte a linha `020`. Para entrar como administrador: `admin@embarcai.com` / `admin123`. Dá para informar uma ocorrência, ver o QR Code, abrir uma linha alternativa, usar o assistente e a tela de Privacidade.

### Celular físico

O celular e o computador precisam estar na mesma rede Wi-Fi. No `local.properties` da raiz do projeto, acrescente o IP do computador:

```properties
embarcai.api.url=http://192.168.0.10:8080
```

Troque `192.168.0.10` pelo IPv4 da máquina. Sincronize o Gradle de novo e rode no aparelho pelo USB. O endereço entra no app na hora da compilação, então uma mudança no IP pede outro Sync e outro Run.

Para gerar um APK, use Build > Build APK(s) depois de definir essa URL. O arquivo sai em `app/build/outputs/apk/debug/app-debug.apk`. No emulador, esse arquivo pode ser arrastado para a janela do dispositivo. No celular, o APK precisa ter sido gerado com o IP do computador. Esse arquivo não vai no Git e não abre no iPhone.

## Testes automatizados

```bash
./gradlew test
mvn -f server/pom.xml test
```

No Windows, o teste do app é `gradlew.bat test`. O plano e as evidências da API estão em [docs/plano-de-testes.md](docs/plano-de-testes.md).

## Segurança e LGPD

O tratamento de dados está em [docs/seguranca-e-lgpd.md](docs/seguranca-e-lgpd.md). No app, a tela fica em Privacidade.

## Projeto Web 

https://embarcai-recife.onrender.com
