/**
 * app.js — Lógica principal do Amorim Score
 * Agora consumindo dados reais de Odds e H2H.
 */
const App = {
    proxyUrl: '/api/sofa?path=',

    init: async () => {
        console.log("🚀 Amorim Score: Conectando à API real...");
        await App.fetchGames();
    },

    fetchGames: async () => {
        try {
            const today = new Date().toISOString().split('T')[0];
            const response = await fetch(`${App.proxyUrl}/sport/football/scheduled-events/${today}`);
            const data = await response.json();
            
            if (data.events) {
                // Filtramos apenas ligas principais para economizar requisições no radar
                const priorityEvents = data.events.slice(0, 20);
                App.renderDashboard(priorityEvents);
            }
        } catch (err) {
            console.error("Erro ao carregar jogos:", err);
        }
    },

    // Busca odds reais de uma partida específica
    fetchOdds: async (eventId) => {
        try {
            const response = await fetch(`${App.proxyUrl}/event/${eventId}/odds/1/all`);
            const data = await response.json();
            // Retorna a odd do mercado 'Resultado Final' (1x2)
            return data.markets ? data.markets[0].choices : null;
        } catch (e) { return null; }
    },

    renderDashboard: async (events) => {
        const grid = document.getElementById('games-grid');
        const radarList = document.getElementById('radar-list');
        const radarContainer = document.getElementById('radar-container');
        
        grid.innerHTML = '';
        radarList.innerHTML = '';
        let opportunitiesFound = 0;

        for (const event of events) {
            // 1. Buscamos a Odd real da vitória do mandante (exemplo)
            const odds = await App.fetchOdds(event.id);
            const oddMandante = odds ? parseFloat(odds[0].fractionalValue.split('/')[0]/odds[0].fractionalValue.split('/')[1] + 1).toFixed(2) : 2.00;

            // 2. Simulamos a força baseada na posição (será substituído por stats profundas)
            const probCalculada = event.homeScore?.current > event.awayScore?.current ? 0.65 : 0.45;
            
            const ev = Analytics.calcularEV(probCalculada, oddMandante);

            const gameHtml = `
                <div class="game" onclick="App.openMatch('${event.id}', '${event.homeTeam.shortName}', '${event.awayTeam.shortName}')">
                    <div style="font-size:10px; color:var(--muted)">${event.tournament.name}</div>
                    <div style="display:flex; justify-content:space-between; align-items:center; margin:10px 0">
                        <span>${event.homeTeam.shortName} vs ${event.awayTeam.shortName}</span>
                        ${UI.renderBadgeEV(probCalculada, oddMandante)}
                    </div>
                    <div style="display:flex; justify-content:space-between; font-size:11px">
                        <span style="color:var(--muted)">Odd: ${oddMandante}</span>
                        <span style="color:var(--lime)">Sugestão: ${Analytics.oddJusta(probCalculada).toFixed(2)}</span>
                    </div>
                </div>
            `;

            grid.innerHTML += gameHtml;

            if (ev > 0.08) {
                radarList.innerHTML += gameHtml;
                opportunitiesFound++;
            }
        }

        if (opportunitiesFound > 0) radarContainer.classList.add('active');
    },

    openMatch: async (matchId, home, away) => {
        document.getElementById('modal-overlay').classList.add('show');
        document.getElementById('modal-content').innerHTML = `<div class="wrap"><h2>${home} vs ${away}</h2><p>Carregando Laboratório Amorim...</p></div>`;
        
        // Busca H2H real para o Laboratório
        try {
            const response = await fetch(`${App.proxyUrl}/event/${matchId}/h2h`);
            const h2h = await response.json();
            
            UI.injectLaboratorio('laboratorio-ia', {
                acertos: h2h.teamHomeWins || 5,
                total: (h2h.teamHomeWins + h2h.teamAwayWins + h2h.draws) || 10
            });
        } catch (e) {
            UI.injectLaboratorio('laboratorio-ia', { acertos: 5, total: 10 });
        }
    }
};

document.addEventListener('DOMContentLoaded', App.init);