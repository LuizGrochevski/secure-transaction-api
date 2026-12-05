/*
 * Cliente da API SecureTx: guarda o JWT, faz as chamadas e padroniza os erros.
 * O token fica em sessionStorage (some ao fechar a aba) e vai no cabeçalho Authorization.
 */
(function (global) {
  'use strict';

  var TOKEN_KEY = 'securetx.token';

  function ApiError(status, message) {
    this.name = 'ApiError';
    this.status = status;
    this.message = message;
  }
  ApiError.prototype = Object.create(Error.prototype);

  var Api = {
    getToken: function () { return sessionStorage.getItem(TOKEN_KEY); },
    setToken: function (t) { sessionStorage.setItem(TOKEN_KEY, t); },
    clearToken: function () { sessionStorage.removeItem(TOKEN_KEY); },

    /** Página protegida: sem token volta para o login. */
    requireLogin: function () {
      if (!Api.getToken()) {
        global.location.replace('index.html');
        return false;
      }
      return true;
    },

    logout: function () {
      Api.clearToken();
      global.location.replace('index.html?saiu=1');
    },

    /**
     * Faz a requisição e devolve { status, data }.
     * Lança ApiError com a mensagem da API (campo "message") em caso de erro.
     * opts.auth = false para rotas públicas (login/cadastro).
     */
    request: function (method, path, body, opts) {
      opts = opts || {};
      var headers = { 'Accept': 'application/json' };
      if (body !== undefined) headers['Content-Type'] = 'application/json';
      if (opts.auth !== false && Api.getToken()) {
        headers['Authorization'] = 'Bearer ' + Api.getToken();
      }

      return fetch(path, {
        method: method,
        headers: headers,
        body: body !== undefined ? JSON.stringify(body) : undefined
      }).catch(function () {
        throw new ApiError(0, 'Não foi possível conectar ao servidor. Verifique sua conexão.');
      }).then(function (res) {
        return res.text().then(function (text) {
          var data = null;
          try { data = text ? JSON.parse(text) : null; } catch (e) { data = null; }

          if (res.ok) return { status: res.status, data: data };

          // Token expirado/ausente numa página protegida: volta ao login
          if (res.status === 401 && opts.auth !== false) {
            Api.clearToken();
            global.location.replace('index.html?expirou=1');
          }
          var msg = (data && data.message) || ('Erro inesperado (HTTP ' + res.status + ').');
          throw new ApiError(res.status, msg);
        });
      });
    }
  };

  /* ---------- utilidades de interface ---------- */

  var Ui = {
    brl: new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }),

    formatDate: function (iso) {
      return new Date(iso).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' });
    },

    /** Mostra mensagem num elemento .alert; tipo: 'erro' | 'sucesso' | 'info'. */
    showMessage: function (el, text, tipo) {
      el.textContent = text;
      el.className = 'alert alert-' + (tipo || 'erro');
      el.hidden = false;
    },

    hideMessage: function (el) {
      el.hidden = true;
      el.textContent = '';
    },

    /** Desabilita o botão e troca o texto enquanto a ação roda. */
    setLoading: function (button, loading, textLoading) {
      if (loading) {
        button.dataset.label = button.textContent;
        button.textContent = textLoading || 'Carregando...';
        button.disabled = true;
        button.setAttribute('aria-busy', 'true');
      } else {
        button.textContent = button.dataset.label || button.textContent;
        button.disabled = false;
        button.removeAttribute('aria-busy');
      }
    }
  };

  global.Api = Api;
  global.ApiError = ApiError;
  global.Ui = Ui;
})(window);
