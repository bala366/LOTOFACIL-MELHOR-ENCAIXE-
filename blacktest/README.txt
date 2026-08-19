BLACKTEST / AUDITORIA

Fluxo do aplicativo:
1. Carrega TXT da Lotofácil.
2. Último resultado = 15 dezenas.
3. Espelho fixo = 10 falhas.
4. Gera C(15,10) = 3.003 grupos.
5. Cada grupo tem 10 falhas fixas + 10 dezenas do último.
6. Ranqueia os grupos pelo histórico e janelas 100/50/20/10.
7. Seleciona o grupo campeão de 20.
8. Gera C(20,15) = 15.504 jogos internos.
9. Ranqueia os jogos e mostra o campeão.

Versão Android V2:
- Sem dependências AndroidX externas.
- gradle.properties incluído com android.useAndroidX=true.
- AGP 8.6.1
- Gradle 8.7
- Java 17
