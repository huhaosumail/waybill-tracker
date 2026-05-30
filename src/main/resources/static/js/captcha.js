(function () {
  const img = document.getElementById("captchaImg");
  const tokenInput = document.getElementById("captchaToken");
  if (!img || !tokenInput) return;

  function loadCaptcha() {
    fetch("/captcha")
      .then((r) => r.json())
      .then((data) => {
        img.src = data.image;
        tokenInput.value = data.token;
      })
      .catch(() => {
        img.alt = "加载失败，点击重试";
      });
  }

  img.addEventListener("click", loadCaptcha);
  loadCaptcha();
})();
