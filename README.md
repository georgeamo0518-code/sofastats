# SofaStats — versão Vercel

Painel web/PWA em português usando a API pública do SofaScore.

## Implantar no Vercel
1. Extraia este ZIP.
2. Envie a pasta inteira para um repositório GitHub.
3. No Vercel, escolha **Add New → Project** e importe o repositório.
4. Framework Preset: **Other**. Não precisa Build Command nem Output Directory.
5. Clique em **Deploy**.
6. Abra o endereço gerado. O proxy já fica configurado como `/api/sofa?path={path}`.

## Como funciona
- `index.html`: aplicação.
- `api/sofa.js`: função serverless que consulta `https://api.sofascore.com/api/v1`.
- `vercel.json`: configuração das funções.
- `manifest.json` e `sw.js`: instalação PWA/offline shell.

A função envia o cabeçalho obrigatório:
`User-Agent: SofaScore/25.1.0 (Android)`

## Observações
- Não é necessário Cloudflare nem VPS.
- O projeto usa endpoints públicos e não oficiais. Disponibilidade, formato e limites podem mudar.
- Nem toda partida terá estatísticas, escalações, shotmap ou H2H.
- IDs incluídos: NBA `132` e Brasileirão Série A `325`.
- A grade de TV pode ser consultada informando o ID do canal.
- Use respeitando os termos e limites do serviço.
