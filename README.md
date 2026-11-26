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

## Como rodar

1. Suba o Postgres. Com Docker: `docker compose up -d`.
2. Suba a API:

```bash
mvn -f server/pom.xml spring-boot:run
```

A API fica em [http://localhost:8080](http://localhost:8080).

3. Abra esta pasta no Android Studio e rode o app num emulador.

O emulador fala com o computador em `http://10.0.2.2:8080`. Esse endereço está em `local.properties`:

```
embarcai.api.url=http://10.0.2.2:8080
```

No celular físico, troque pelo IP da máquina na mesma rede, por exemplo `http://192.168.0.10:8080`, e sincronize o Gradle de novo.

A linha de demonstração é a **020**. A conta da equipe criada pelo servidor é `admin@embarcai.com` / `admin123`.

## Testes

```bash
./gradlew test
mvn -f server/pom.xml test
```

O plano e as evidências da API estão em [docs/plano-de-testes.md](docs/plano-de-testes.md).

## Segurança e LGPD

O tratamento de dados está em [docs/seguranca-e-lgpd.md](docs/seguranca-e-lgpd.md). No app, a tela fica em Privacidade.
