(function () {
  'use strict';

  var form = document.getElementById('form-cadastro');
  var botao = document.getElementById('btn-cadastrar');
  var msg = document.getElementById('mensagem');

  form.addEventListener('submit', function (ev) {
    ev.preventDefault();
    Ui.hideMessage(msg);

    var email = form.email.value.trim();
    var senha = form.senha.value;
    var confirmacao = form.confirmacao.value;

    // Validação no navegador só para ajudar o usuário; a API valida de novo
    if (!email || !form.email.checkValidity()) {
      Ui.showMessage(msg, 'Informe um e-mail válido.');
      return;
    }
    if (senha.length < 12) {
      Ui.showMessage(msg, 'A senha deve ter pelo menos 12 caracteres.');
      return;
    }
    if (senha !== confirmacao) {
      Ui.showMessage(msg, 'As senhas não conferem.');
      return;
    }

    Ui.setLoading(botao, true, 'Cadastrando...');
    Api.request('POST', '/auth/register', { email: email, password: senha }, { auth: false })
      .then(function (res) {
        Api.setToken(res.data.accessToken);
        window.location.replace('painel.html?novo=1');
      })
      .catch(function (err) {
        Ui.showMessage(msg, err.message);
        Ui.setLoading(botao, false);
      });
  });
})();
