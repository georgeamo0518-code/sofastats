/**
 * app.js — Lógica principal do Amorim Score
 * Conecta a API do SofaScore aos motores de análise e interface.
 */
const App = {
    proxyUrl: '/api/sofa?path=',

    init: async () => {
        console.log("🚀 Amorim Score iniciado...");
        await App.fetchGames();
    },

    fetchGames: async () => {
        try {
            const today = new Date().toISOString().split('T')[0];
            const response = await fetch(`${App.proxyUrl}/sport/football/scheduled-events/${today}`);
            const data = await response.json();
            
            if (data.events) {
                App.renderDashboard(data.events);
            }
        } catch (err) {
            console.error("Erro ao carregar jogos:", err);
        }
    },

    renderDashboard: (events) => {
        const grid = document.getElementById('games-grid');
        const radarList = document.getElementById('radar-list');
        const radarContainer = document.getElementById('radar-container');
        const countEl = document.getElementById('match-count');

        grid.innerHTML = '';
        radarList.innerHTML = '';
        countEl.innerText = events.length;

        let opportunitiesFound = 0;

        events.forEach(event => {
            // Simulação de dados para o cálculo (em produção, viria de endpoints de stats/odds)
            // Aqui aplicamos o Motor de Analytics em tempo real
            const mockStats = {
                acertos: Math.floor(Math.random() * 10), 
                total: 10,
                oddAtual: (Math.random() * (3.0 - 1.2) + 1.2).toFixed(2)
            };

            const probReal = Analytics.probAjustada(mockStats.acertos, mockStats.total);
            const ev = Analytics.calcularEV(probReal, mockStats.oddAtual);

            const gameHtml = `
                <div class="game" onclick="App.openMatch('${event.id}')">
                    <div style="font-size:10px; color:var(--muted)">${event.tournament.name}</div>
                    <div style="display:flex; justify-content:space-between; align-items:center; margin:10px 0">
                        <span>${event.homeTeam.shortName} vs ${event.awayTeam.shortName}</span>
                        ${UI.renderBadgeEV(probReal, mockStats.oddAtual)}
                    </div>
                    <div style="font-size:11px; color:var(--lime)">Odd Sugerida: ${Analytics.oddJusta(probReal) ? Analytics.oddJusta(probReal).toFixed(2) : 'N/A'}</div>
                </div>
            `;

            grid.innerHTML += gameHtml;

            // Se o EV for maior que 10%, vai para o Radar de Oportunidades
            if (ev > 0.10) {
                radarList.innerHTML += gameHtml;
                opportunitiesFound++;
            }
        });

        if (opportunitiesFound > 0) {
            radarContainer.classList.add('active');
        }
    },

    openMatch: (matchId) => {
        document.getElementById('modal-overlay').classList.add('show');
        // Aqui injetamos o Laboratório Amorim com dados específicos do jogo
        UI.injectLaboratorio('laboratorio-ia', {
            acertos: 7,
            total: 10
        });
    }
};

// Inicializa quando o DOM estiver pronto
document.addEventListener('DOMContentLoaded', App.init);