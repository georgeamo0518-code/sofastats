/**
 * ui_integration.js — Gerencia a exibição das análises no Amorim Score
 */
const UI = {
    // Renderiza o selo de Valor Esperado (EV) nos cards de jogo
    renderBadgeEV: (prob, odd) => {
        const ev = Analytics.calcularEV(prob, odd);
        const color = ev > 0.05 ? '#b8f36b' : (ev > 0 ? '#f4c76a' : '#ff697b');
        const label = ev > 0 ? `+${(ev * 100).toFixed(1)}% EV` : `${(ev * 100).toFixed(1)}% EV`;
        
        return `<span style="background:${color}; color:#111; padding:2px 6px; border-radius:4px; font-weight:bold; font-size:10px; margin-left:8px">${label}</span>`;
    },

    // Cria o painel do Laboratório Amorim dentro do modal da partida
    injectLaboratorio: (containerId, stats) => {
        const container = document.getElementById(containerId);
        if (!container) return;

        const analise = Analytics.intervaloConfianca(stats.acertos, stats.total);
        const probFinal = Analytics.probAjustada(stats.acertos, stats.total);

        container.innerHTML = `
            <div style="background:var(--panel2); padding:15px; border-radius:12px; margin-top:15px; border:1px solid var(--line)">
                <h3 style="margin-top:0; font-size:14px; color:var(--lime)">🧪 Laboratório Amorim</h3>
                <div style="display:grid; grid-template-columns: 1fr 1fr; gap:10px; margin-bottom:10px">
                    <div>
                        <small style="color:var(--muted)">Probabilidade Real</small>
                        <div style="font-size:18px; font-weight:bold">${(probFinal * 100).toFixed(1)}%</div>
                    </div>
                    <div>
                        <small style="color:var(--muted)">Confiança da Amostra</small>
                        <div style="font-size:18px; font-weight:bold">${((1 - (analise.max - analise.min)) * 100).toFixed(0)}%</div>
                    </div>
                </div>
                <div style="height:6px; background:var(--line); border-radius:3px; overflow:hidden">
                    <div style="width:${(probFinal * 100).toFixed(0)}%; height:100%; background:var(--lime)"></div>
                </div>
                <p style="font-size:11px; color:var(--muted); margin-top:8px">
                    ${stats.total < 10 ? '⚠️ Amostra pequena. O risco é elevado.' : '✅ Amostra sólida para análise.'}
                </p>
            </div>
        `;
    }
};