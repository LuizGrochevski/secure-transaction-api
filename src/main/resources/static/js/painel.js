(function () {
  'use strict';

  if (!Api.requireLogin()) return;

  var el = function (id) { return document.getElementById(id); };
  var msg = el('mensagem');
  var msgTransf = el('msg-transferencia');
  var formTransf = el('form-transferencia');
  var btnTransf = el('btn-transferir');
  var modal = el('modal-mfa');
  var formMfa = el('form-mfa');
  var msgMfa = el('msg-mfa');
  var btnConfirmar = el('btn-confirmar-mfa');

  var desafioAtual = null; // challengeId da transferência aguardando MFA

  var SITUACAO = {
    COMPLETED: 'Concluída',
    PENDING_MFA: 'Aguardando confirmação',
    FAILED: 'Falhou',
    CANCELLED: 'Cancelada'
  };

  el('btn-sair').addEventListener('click', Api.logout);

  if (new URLSearchParams(window.location.search).has('novo')) {
    Ui.showMessage(msg, 'Conta criada! Ative o MFA para poder fazer transferências a partir de R$ 500,00.', 'sucesso');
  }

  /* ---------- conta ---------- */

  function carregarConta() {
    return Api.request('GET', '/accounts/me').then(function (res) {
      var c = res.data;
      el('usuario-email').textContent = c.email;
      el('saldo').textContent = Ui.brl.format(c.balance);
      el('chave-pix').textContent = c.pixKey;

      var selo = el('mfa-status');
      selo.textContent = c.mfaEnabled ? 'Ativo' : 'Inativo';
      selo.className = 'selo ' + (c.mfaEnabled ? 'selo-ok' : 'selo-alerta');
      el('mfa-link').hidden = c.mfaEnabled;
    });
  }

  el('btn-copiar').addEventListener('click', function () {
    var chave = el('chave-pix').textContent;
    var botao = this;
    if (!navigator.clipboard) {
      Ui.showMessage(msg, 'Copie manualmente: ' + chave, 'info');
      return;
    }
    navigator.clipboard.writeText(chave).then(function () {
      botao.textContent = 'Copiada!';
      setTimeout(function () { botao.textContent = 'Copiar'; }, 1500);
    });
  });

  /* ---------- extrato ---------- */

  function celula(texto, classe) {
    var td = document.createElement('td');
    td.textContent = texto; // textContent: nunca interpreta HTML vindo da API
    if (classe) td.className = classe;
    return td;
  }

  function carregarExtrato() {
    var corpo = el('extrato');
    return Api.request('GET', '/transfers').then(function (res) {
      corpo.replaceChildren();
      if (!res.data || res.data.length === 0) {
        var tr = document.createElement('tr');
        var td = celula('Nenhuma transferência ainda.', 'vazio');
        td.colSpan = 5;
        tr.appendChild(td);
        corpo.appendChild(tr);
        return;
      }
      res.data.forEach(function (t) {
        var enviada = t.direction === 'ENVIADA';
        var tr = document.createElement('tr');
        tr.appendChild(celula(Ui.formatDate(t.createdAt)));
        tr.appendChild(celula(enviada ? 'Enviada' : 'Recebida'));
        tr.appendChild(celula(t.counterpartPixKey));
        tr.appendChild(celula(SITUACAO[t.status] || t.status));
        // Sinal e cor só quando o dinheiro de fato saiu ou entrou
        var concluida = t.status === 'COMPLETED';
        var sinal = concluida ? (enviada ? '− ' : '+ ') : '';
        var classe = concluida ? (enviada ? ' saida' : ' entrada') : '';
        tr.appendChild(celula(sinal + Ui.brl.format(t.amount), 'valor' + classe));
        corpo.appendChild(tr);
      });
    });
  }

  function atualizarTudo() {
    return Promise.all([carregarConta(), carregarExtrato()]).catch(function (err) {
      Ui.showMessage(msg, err.message);
    });
  }

  /* ---------- transferência ---------- */

  formTransf.addEventListener('submit', function (ev) {
    ev.preventDefault();
    Ui.hideMessage(msgTransf);

    var chave = formTransf.chave.value.trim();
    var valor = formTransf.valor.value.trim();

    if (!chave) {
      Ui.showMessage(msgTransf, 'Informe a chave PIX de destino.');
      return;
    }
    if (!/^\d+(\.\d{1,2})?$/.test(valor) || Number(valor) <= 0) {
      Ui.showMessage(msgTransf, 'Informe um valor maior que zero, com até 2 casas decimais.');
      return;
    }

    Ui.setLoading(btnTransf, true, 'Enviando...');
    // O valor vai como texto ("10.50") para não sofrer arredondamento de ponto flutuante
    Api.request('POST', '/transfers', { toPixKey: chave, amount: valor })
      .then(function (res) {
        if (res.status === 202) {
          abrirModalMfa(res.data, chave);
          return;
        }
        Ui.showMessage(msgTransf, 'Transferência de ' + Ui.brl.format(res.data.amount) + ' concluída.', 'sucesso');
        formTransf.reset();
        return atualizarTudo();
      })
      .catch(function (err) {
        var texto = err.message;
        if (err.status === 409 && texto.indexOf('Ative o MFA') === 0) texto += '. Use o link "Ativar agora" no cartão da sua conta.';
        Ui.showMessage(msgTransf, texto);
      })
      .then(function () { Ui.setLoading(btnTransf, false); });
  });

  /* ---------- modal MFA ---------- */

  function abrirModalMfa(dados, chave) {
    desafioAtual = dados.challengeId;
    el('resumo-mfa').textContent = 'Transferência de ' + Ui.brl.format(dados.amount) +
      ' para a chave ' + chave + '. Abra o app autenticador e digite o código atual.';
    Ui.hideMessage(msgMfa);
    formMfa.codigo.value = '';
    modal.showModal();
    formMfa.codigo.focus();
  }

  function fecharModal() {
    modal.close();
    desafioAtual = null;
  }

  el('btn-cancelar-mfa').addEventListener('click', function () {
    fecharModal();
    Ui.showMessage(msgTransf, 'Transferência não confirmada. Nenhum valor foi debitado.', 'info');
    carregarExtrato().catch(function () {});
  });

  formMfa.addEventListener('submit', function (ev) {
    ev.preventDefault();
    Ui.hideMessage(msgMfa);

    var codigo = formMfa.codigo.value.trim();
    if (!/^\d{6}$/.test(codigo)) {
      Ui.showMessage(msgMfa, 'O código deve ter exatamente 6 dígitos.');
      return;
    }

    Ui.setLoading(btnConfirmar, true, 'Confirmando...');
    Api.request('POST', '/transfers/confirm-mfa', { challengeId: desafioAtual, code: codigo })
      .then(function (res) {
        fecharModal();
        Ui.showMessage(msgTransf, 'Transferência de ' + Ui.brl.format(res.data.amount) + ' confirmada e concluída.', 'sucesso');
        formTransf.reset();
        return atualizarTudo();
      })
      .catch(function (err) {
        Ui.showMessage(msgMfa, err.message);
        formMfa.codigo.select();
      })
      .then(function () { Ui.setLoading(btnConfirmar, false); });
  });

  // ESC fecha o modal: trata como cancelamento
  modal.addEventListener('cancel', function () { desafioAtual = null; });

  atualizarTudo();
})();
