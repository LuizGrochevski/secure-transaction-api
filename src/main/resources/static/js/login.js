(function () {
  'use strict';

  var form = document.getElementById('form-login');
  var botao = document.getElementById('btn-entrar');
  var msg = document.getElementById('mensagem');

  // Já logado: vai direto para o painel
  if (Api.getToken()) {
    window.location.replace('painel.html');
    return;
  }

  var params = new URLSearchParams(window.location.search);
  if (params.has('expirou')) Ui.showMessage(msg, 'Sua sessão expirou. Entre novamente.', 'info');
  if (params.has('saiu')) Ui.showMessage(msg, 'Você saiu da sua conta.', 'info');

  form.addEventListener('submit', function (ev) {
    ev.preventDefault();
    Ui.hideMessage(msg);

    var email = form.email.value.trim();
    var senha = form.senha.value;
    if (!email || !senha) {
      Ui.showMessage(msg, 'Preencha e-mail e senha.');
      return;
    }

    Ui.setLoading(botao, true, 'Entrando...');
    Api.request('POST', '/auth/login', { email: email, password: senha }, { auth: false })
      .then(function (res) {
        Api.setToken(res.data.accessToken);
        window.location.replace('painel.html');
      })
      .catch(function (err) {
        Ui.showMessage(msg, err.message);
        Ui.setLoading(botao, false);
      });
  });
})();
