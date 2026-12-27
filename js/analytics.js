/**
 * analytics.js — Motor de análise do Amorim Score
 * Responsável por transformar estatísticas brutas em decisões de aposta.
 */
(function (root, factory) {
  const api = factory();
  if (typeof module !== 'undefined' && module.exports) module.exports = api;
  if (root) root.Analytics = api;
})(typeof globalThis !== 'undefined' ? globalThis : this, function () {
  'use strict';

  return {
    /**
     * Probabilidade ajustada (Beta-Binomial).
     * Evita que 2/2 jogos vire 100% de probabilidade.
     */
    probAjustada: (acertos, total, taxaBase = 0.5, forca = 8) => {
      if (total === 0) return taxaBase;
      const alpha = taxaBase * forca;
      const beta = (1 - taxaBase) * forca;
      return (acertos + alpha) / (total + alpha + beta);
    },

    /**
     * Calcula o Valor Esperado (EV).
     * EV = (Probabilidade * Odd) - 1
     */
    calcularEV: (prob, odd) => (prob * odd) - 1,

    /**
     * Intervalo de Confiança de Wilson (95%).
     * Essencial para saber se a amostra é confiável.
     */
    intervaloConfianca: (k, n) => {
      if (n === 0) return { min: 0, max: 1 };
      const z = 1.96;
      const p = k / n;
      const denom = 1 + z * z / n;
      const centro = (p + z * z / (2 * n)) / denom;
      const erro = z / denom * Math.sqrt(p * (1 - p) / n + z * z / (4 * n * n));
      return { min: Math.max(0, centro - erro), max: Math.min(1, centro + erro) };
    },

    /**
     * Modelo de Poisson para mercados de Gols/Escanteios.
     */
    poisson: (lambda, k) => {
      const f = (n) => (n <= 1 ? 1 : n * f(n - 1));
      return (Math.pow(lambda, k) * Math.exp(-lambda)) / f(k);
    },

    /**
     * Probabilidade de 'Mais de X' usando Poisson.
     */
    probOver: (lambda, linha) => {
      let probUnder = 0;
      for (let i = 0; i <= Math.floor(linha); i++) {
        probUnder += (Math.pow(lambda, i) * Math.exp(-lambda)) / [1, 1, 2, 6, 24, 120, 720, 5040, 40320][i]; // Fatorial rápido até 8
      }
      return 1 - probUnder;
    }
  };
});