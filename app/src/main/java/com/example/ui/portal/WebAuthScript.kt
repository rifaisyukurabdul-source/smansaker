package com.example.ui.portal

import org.json.JSONObject

object WebAuthScript {

  /**
   * Attaches a lightweight listener on app-smansaker.netlify.app that detects when a user
   * manually submits a login form with a username/email/NIS and password, forwarding them
   * to the Android bridge so the app can offer saving them encrypted for auto-login.
   */
  const val CAPTURE_LOGIN_SCRIPT: String =
    """
    (function() {
      if (window.__smansakerAuthHooked) return;
      window.__smansakerAuthHooked = true;

      function isVisible(el) {
        if (!el) return false;
        var rect = el.getBoundingClientRect();
        return rect.width > 0 && rect.height > 0 && getComputedStyle(el).visibility !== 'hidden';
      }

      function findUsernameInput(pwInput) {
        var scope = pwInput.form || pwInput.closest('form') || document;
        var inputs = Array.prototype.slice.call(
          scope.querySelectorAll('input[type="email"], input[type="text"], input[type="tel"], input:not([type])')
        );
        var visible = inputs.filter(function(el) {
          return el !== pwInput && !el.disabled && !el.readOnly && isVisible(el);
        });
        if (visible.length === 0 && scope !== document) {
          var allInputs = Array.prototype.slice.call(
            document.querySelectorAll('input[type="email"], input[type="text"], input[type="tel"], input:not([type])')
          );
          visible = allInputs.filter(function(el) {
            return el !== pwInput && !el.disabled && !el.readOnly && isVisible(el);
          });
        }
        for (var i = 0; i < visible.length; i++) {
          var hint = ((visible[i].name || '') + ' ' + (visible[i].id || '') + ' ' + (visible[i].placeholder || '')).toLowerCase();
          if (/user|email|nis|nip|akun|login|id/.test(hint)) {
            return visible[i];
          }
        }
        return visible.length > 0 ? visible[0] : null;
      }

      function captureActiveLogin() {
        if (window.__smansakerAutoSubmitting) return;
        var pwInputs = Array.prototype.slice.call(document.querySelectorAll('input[type="password"]'));
        for (var i = 0; i < pwInputs.length; i++) {
          var pw = pwInputs[i];
          if (!pw.value || !isVisible(pw)) continue;
          var userEl = findUsernameInput(pw);
          var userVal = userEl ? (userEl.value || '').trim() : '';
          if (userVal.length > 0 && pw.value.length > 0 && window.SmansakerAuthBridge) {
            window.SmansakerAuthBridge.onCredentialsSubmitted(userVal, pw.value);
            return;
          }
        }
      }

      document.addEventListener('submit', function() {
        captureActiveLogin();
      }, true);

      document.addEventListener('click', function(ev) {
        var btn = ev.target && ev.target.closest ? ev.target.closest('button, input[type="submit"]') : null;
        if (btn) {
          captureActiveLogin();
        }
      }, true);
    })();
    """

  /**
   * Finds the visible login form on the current page, fills username and password using
   * React/Vue-compatible native value setters + input/change events, and clicks submit.
   */
  fun buildAutoLoginScript(username: String, password: String): String {
    val quotedUser = JSONObject.quote(username)
    val quotedPass = JSONObject.quote(password)
    return """
      (function() {
        var targetUser = $quotedUser;
        var targetPass = $quotedPass;
        var attempts = 0;
        var maxAttempts = 12;

        function isVisible(el) {
          if (!el) return false;
          var rect = el.getBoundingClientRect();
          return rect.width > 0 && rect.height > 0 && getComputedStyle(el).visibility !== 'hidden';
        }

        function setNativeValue(el, value) {
          var proto = window.HTMLInputElement && window.HTMLInputElement.prototype;
          var descriptor = proto ? Object.getOwnPropertyDescriptor(proto, 'value') : null;
          if (descriptor && descriptor.set) {
            descriptor.set.call(el, value);
          } else {
            el.value = value;
          }
          el.dispatchEvent(new Event('input', { bubbles: true }));
          el.dispatchEvent(new Event('change', { bubbles: true }));
        }

        function findUsernameInput(pwInput) {
          var scope = pwInput.form || pwInput.closest('form') || document;
          var inputs = Array.prototype.slice.call(
            scope.querySelectorAll('input[type="email"], input[type="text"], input[type="tel"], input:not([type])')
          ).filter(function(el) {
            return el !== pwInput && !el.disabled && !el.readOnly && isVisible(el);
          });
          if (inputs.length === 0 && scope !== document) {
            inputs = Array.prototype.slice.call(
              document.querySelectorAll('input[type="email"], input[type="text"], input[type="tel"], input:not([type])')
            ).filter(function(el) {
              return el !== pwInput && !el.disabled && !el.readOnly && isVisible(el);
            });
          }
          for (var i = 0; i < inputs.length; i++) {
            var hint = ((inputs[i].name || '') + ' ' + (inputs[i].id || '') + ' ' + (inputs[i].placeholder || '')).toLowerCase();
            if (/user|email|nis|nip|akun|login|id/.test(hint)) return inputs[i];
          }
          return inputs.length > 0 ? inputs[0] : null;
        }

        function findSubmitButton(pwInput) {
          var scope = pwInput.form || pwInput.closest('form') || document;
          var submit = scope.querySelector('button[type="submit"], input[type="submit"]');
          if (submit && isVisible(submit) && !submit.disabled) return submit;
          var buttons = Array.prototype.slice.call(scope.querySelectorAll('button'));
          for (var i = 0; i < buttons.length; i++) {
            var b = buttons[i];
            if (!isVisible(b) || b.disabled) continue;
            var txt = (b.innerText || b.textContent || '').toLowerCase();
            if (/masuk|login|sign in|submit|kirim/.test(txt)) return b;
          }
          return buttons.length === 1 && isVisible(buttons[0]) ? buttons[0] : null;
        }

        function tryFillAndSubmit() {
          attempts++;
          var pwInputs = Array.prototype.slice.call(document.querySelectorAll('input[type="password"]'))
            .filter(function(el) { return !el.disabled && isVisible(el); });

          if (pwInputs.length === 0) {
            if (attempts < maxAttempts) {
              setTimeout(tryFillAndSubmit, 300);
            } else if (window.SmansakerAuthBridge) {
              window.SmansakerAuthBridge.onLoginFormAbsent();
            }
            return;
          }

          var pwInput = pwInputs[0];
          var userInput = findUsernameInput(pwInput);
          if (!userInput) return;

          window.__smansakerAutoSubmitting = true;
          setNativeValue(userInput, targetUser);
          setNativeValue(pwInput, targetPass);

          setTimeout(function() {
            var btn = findSubmitButton(pwInput);
            if (btn) {
              btn.click();
            } else if (pwInput.form) {
              if (pwInput.form.requestSubmit) {
                pwInput.form.requestSubmit();
              } else {
                pwInput.form.submit();
              }
            }
            if (window.SmansakerAuthBridge) {
              window.SmansakerAuthBridge.onAutoLoginSubmitted();
            }
            setTimeout(function() {
              window.__smansakerAutoSubmitting = false;
            }, 1000);
          }, 160);
        }

        tryFillAndSubmit();
      })();
    """
  }
}
