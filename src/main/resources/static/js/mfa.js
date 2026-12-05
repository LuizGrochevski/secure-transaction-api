(function () {
  'use strict';

  if (!Api.requireLogin()) return;

  var el = function (id) { return document.getElementById(id); };
  var msg = el('mensagem');
  var btnGerar = el('btn-gerar');
  var formAtivar = el('form-ativar');
  var btnAtivar = el('btn-ativar');

  el('btn-sair').addEventListener('click', Api.logout);

  // Se o MFA já estiver ativo, não há o que fazer aqui
  Api.request('GET', '/accounts/me').then(function (res) {
    if (res.data.mfaEnabled) {
      el('etapa-gerar').hidden = true;
      Ui.showMessage(msg, 'O MFA já está ativo nesta conta.', 'sucesso');
    }
  }).catch(function (err) { Ui.showMessage(msg, err.message); });

  /** Desenha o QR Code da URI otpauth:// como imagem (biblioteca qrcode-generator, local). */
  function desenharQr(uri) {
    var qr = qrcode(0, 'M'); // 0 = tamanho automático, correção de erro média
    qr.addData(uri);
    qr.make();
    el('qr').src = qr.createDataURL(6, 4);
  }

  btnGerar.addEventListener('click', function () {
    Ui.hideMessage(msg);
    Ui.setLoading(btnGerar, true, 'Gerando...');
    Api.request('POST', '/mfa/setup')
      .then(function (res) {
        desenharQr(res.data.otpauthUri);
        el('segredo').textContent = res.data.secret;
        el('etapa-gerar').hidden = true;
        el('etapa-ativar').hidden = false;
        formAtivar.codigo.focus();
      })
      .catch(function (err) {
        Ui.showMessage(msg, err.message);
        Ui.setLoading(btnGerar, false);
      });
  });

  formAtivar.addEventListener('submit', function (ev) {
    ev.preventDefault();
    Ui.hideMessage(msg);

    var codigo = formAtivar.codigo.value.trim();
    if (!/^\d{6}$/.test(codigo)) {
      Ui.showMessage(msg, 'O código deve ter exatamente 6 dígitos.');
      return;
    }

    Ui.setLoading(btnAtivar, true, 'Ativando...');
    Api.request('POST', '/mfa/enable', { code: codigo })
      .then(function () {
        el('etapa-ativar').hidden = true;
        Ui.showMessage(msg, 'MFA ativado! Redirecionando para o painel...', 'sucesso');
        setTimeout(function () { window.location.replace('painel.html'); }, 1500);
      })
      .catch(function (err) {
        var texto = err.message;
        if (err.status === 400) texto += '. Confira se o relógio do celular está certo e use o código atual.';
        Ui.showMessage(msg, texto);
        Ui.setLoading(btnAtivar, false);
        formAtivar.codigo.select();
      });
  });
})();
