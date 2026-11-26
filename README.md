# Embarcaí Android

Aplicativo Android nativo, em Java, dos alertas colaborativos de ônibus do Embarcaí no Grande Recife. Este repositório é só o mobile: o app e a API que ele usa. Não há site.

## O que o app faz

- Consulta de linha e linhas perto de você
- Ocorrências com foto do trajeto, confirmação e previsão da IA
- Relato com classificação automática do texto
- QR Code que abre a linha no aplicativo
- Assistente
- Conta, cadastro com consentimento e exclusão dos dados
- Pedido de linha nova
- Área da equipe: pedidos, cadastro e QR Code

A API Spring Boot está em `server/`. Os testes, o plano e a LGPD estão em `docs/`.

## Para a professora testar

Não há site. O app abre no Android Studio, com a API deste repositório.

1. Clone https://github.com/biaa-araujo/embarcaiMobile.
2. Instale o [Android Studio](https://developer.android.com/studio) (ele baixa o SDK) e o Java 21. O Postgres pode ser o Docker: `docker compose up -d`.
3. Na pasta do projeto, suba a API: `mvn -f server/pom.xml spring-boot:run`. Ela fica em http://localhost:8080.
4. No Android Studio, abra esta pasta, espere o Gradle sincronizar e crie um emulador (Device Manager). Aperte Run.
5. O emulador já aponta para `http://10.0.2.2:8080`, que é o computador visto de dentro do emulador. Não precisa configurar isso.

No app, consulte a linha **020**. Para entrar: `admin@embarcai.com` / `admin123`. Dá para informar uma ocorrência, ver o QR Code, abrir o assistente e a tela de Privacidade.

Num celular de verdade, celular e computador precisam estar na mesma rede. Em `local.properties`, use o IP do computador, por exemplo `embarcai.api.url=http://192.168.0.10:8080`, e sincronize o Gradle de novo.

Os testes automáticos, sem abrir o app:

```bash
./gradlew test
mvn -f server/pom.xml test
```

O plano e as evidências da API estão em [docs/plano-de-testes.md](docs/plano-de-testes.md).

## Segurança e LGPD

O tratamento de dados está em [docs/seguranca-e-lgpd.md](docs/seguranca-e-lgpd.md). No app, a tela fica em Privacidade.
