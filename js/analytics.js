/**
 * analytics.js — Motor de análise Amorim Score
 * Inspirado em lógica H2H profissional para futebol.
 */
(function (root, factory) {
  const api = factory();
  if (typeof module !== 'undefined' && module.exports) module.exports = api;
  if (root) root.Analytics = api;
})(typeof globalThis !== 'undefined' ? globalThis : this, function () {
  'use strict';

  return {
    // Calcula Probabilidade baseada em frequência H2H
    calcularProbH2H: (eventos, total) => {
      if (total === 0) return 0.5;
      // Aplica suavização de Laplace para evitar 0% ou 100%
      return (eventos + 1) / (total + 2);
    },

    // Identifica Valor (CLV) comparando com a Odd da Bet365/Pinnacle
    identificarValor: (probCalculada, oddMercado) => {
      const probMercado = 1 / oddMercado;
      return probCalculada > probMercado ? (probCalculada * oddMercado) - 1 : 0;
    },

    // Lógica para mercado de Ambas Marcam (BTTS)
    analisarBTTS: (h2hMatches) => {
      const bttsSim = h2hMatches.filter(m => m.homeScore > 0 && m.awayScore > 0).length;
      return (bttsSim / h2hMatches.length) || 0;
    },

    // Lógica para Over 2.5 Gols
    analisarOver25: (h2hMatches) => {
      const over25 = h2hMatches.filter(m => (m.homeScore + m.awayScore) > 2.5).length;
      return (over25 / h2hMatches.length) || 0;
    },

    // Odd Justa (Fair Price)
    oddJusta: (prob) => prob > 0 ? 1 / prob : 0
  };
});