# Embarcaí Android

App nativo Android, em Java, dos alertas colaborativos de ônibus do Embarcaí no Grande Recife.

Este projeto é só o aplicativo. A API continua no projeto servidor (`Projeto-Mobilidade-Urbana-Recife`), em Spring Boot, na porta 8080.

## O que o app faz

- Consulta de linha e linhas perto de você
- Ocorrências, confirmação e previsão da IA
- Relato com classificação automática do texto
- Assistente
- Conta, cadastro e exclusão dos dados
- Pedido de linha nova
- Área da equipe: pedidos, cadastro e QR Code

## Como rodar

1. Suba a API do outro projeto (`npm run dev` lá, ou só o Spring Boot na porta 8080).
2. Abra esta pasta no Android Studio.
3. Rode o app num emulador.

O emulador fala com o computador em `http://10.0.2.2:8080`. Esse endereço está em `local.properties`:

```
embarcai.api.url=http://10.0.2.2:8080
```

No celular físico, troque pelo IP da máquina na mesma rede, por exemplo `http://192.168.0.10:8080`, e sincronize o Gradle de novo.

A linha de demonstração é a **020**. A conta da equipe criada pelo servidor é `admin@embarcai.com` / `admin123`.

## Testes

```bash
./gradlew test
```
