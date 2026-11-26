# Chamada Falsa

Simula uma chamada recebida usando o **ecrã de chamadas do próprio telemóvel** (Telecom / ConnectionService do Android). A app não desenha nenhum ecrã de chamada — quem mostra a chamada, toca e vibra é o marcador do sistema.

## Compilar a APK

**Opção A — GitHub (sem instalar nada):**
1. Cria um repositório novo no GitHub e envia esta pasta toda (incluindo `.github/`).
2. Vai a **Actions** → "Compilar APK" → espera ~3 min.
3. Abre a execução e descarrega o artefacto `ChamadaFalsa-apk` (é um .zip com a APK lá dentro).

**Opção B — Android Studio:** File → Open → esta pasta → Build → Build APK(s).

## Instalar e configurar no Redmi
1. Instala a APK (aceita "instalar de origens desconhecidas").
2. Abre a app → **Ativar conta de chamadas** → liga a conta "Telemóvel" / "Chamada Falsa".
   - Se o botão não abrir nada: Definições → Apps → Definições das apps do sistema → Telefone/Chamadas → *Contas de chamadas* (o nome varia com a versão do HyperOS/MIUI).
3. **Definições da app** → Poupança de bateria → *Sem restrições*; ativa *Arranque automático*.
4. Escreve o contacto e os segundos → **Agendar chamada**. Podes bloquear o ecrã.

## Formato do contacto
- `912345678` → o telemóvel mostra o contacto da agenda se existir.
- `Mãe` → mostra o nome.
- `Mãe, 912345678` → nome + número.

## Limitações conhecidas
- Ao atender, a chamada fica "ativa" mas sem som do outro lado.
- A chamada pode ficar registada no histórico de chamadas.
- Em algumas versões do HyperOS a página "Contas de chamadas" não existe. Nesse caso o sistema recusa a chamada e a app mostra uma notificação de erro.
