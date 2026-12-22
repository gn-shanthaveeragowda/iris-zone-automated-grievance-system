/* Language selector behaviour for IRIS ZONE (English / Kannada).
 * The server decides the language from the iris_language cookie; this script only
 *  - opens/closes the dropdown (click, Enter/Space, Esc, arrow keys, outside click),
 *  - keeps the current page's query string when switching (e.g. /track/result?complaintId=...),
 *  - mirrors the choice into localStorage and restores it if the cookie was cleared.
 * Without JavaScript the menu items are ordinary ?lang=en / ?lang=kn links. */
(function () {
  'use strict';
  var KEY = 'iris_language';
  function valid(v) { return v === 'en' || v === 'kn'; }
  function store(v) { try { localStorage.setItem(KEY, v); } catch (e) { /* storage blocked */ } }
  function read() { try { return localStorage.getItem(KEY); } catch (e) { return null; } }
  function hasCookie() { return document.cookie.split('; ').some(function (c) { return c.indexOf(KEY + '=') === 0; }); }
  function urlWithLang(lang) {
    var u = new URL(window.location.href);
    u.searchParams.set('lang', lang);
    return u.pathname + u.search;
  }

  var current = document.documentElement.getAttribute('lang') === 'kn' ? 'kn' : 'en';
  var saved = read();
  // Cookie missing (cleared/expired) but the visitor previously chose Kannada: restore it once.
  if (!hasCookie() && valid(saved) && saved !== current && window.location.search.indexOf('lang=') < 0) {
    window.location.replace(urlWithLang(saved));
    return;
  }
  if (hasCookie()) { store(current); }

  function init(root) {
    var btn = root.querySelector('.lang-btn');
    var menu = root.querySelector('.lang-menu');
    if (!btn || !menu) return;
    var items = Array.prototype.slice.call(menu.querySelectorAll('a[data-lang]'));

    function close(focusBtn) {
      menu.hidden = true;
      btn.setAttribute('aria-expanded', 'false');
      if (focusBtn) btn.focus();
    }
    function open() {
      menu.hidden = false;
      btn.setAttribute('aria-expanded', 'true');
      var cur = items.filter(function (a) { return a.getAttribute('aria-current') === 'true'; })[0] || items[0];
      if (cur) cur.focus();
    }
    btn.addEventListener('click', function () { menu.hidden ? open() : close(false); });
    btn.addEventListener('keydown', function (e) {
      if (e.key === 'ArrowDown') { e.preventDefault(); if (menu.hidden) open(); }
    });
    menu.addEventListener('keydown', function (e) {
      var i = items.indexOf(document.activeElement);
      if (e.key === 'Escape') { e.preventDefault(); close(true); }
      else if (e.key === 'ArrowDown') { e.preventDefault(); items[(i + 1) % items.length].focus(); }
      else if (e.key === 'ArrowUp') { e.preventDefault(); items[(i - 1 + items.length) % items.length].focus(); }
      else if (e.key === 'Tab') { close(false); }
    });
    items.forEach(function (a) {
      a.addEventListener('click', function (e) {
        var lang = a.getAttribute('data-lang');
        if (!valid(lang)) return;
        e.preventDefault();
        store(lang);
        window.location.assign(urlWithLang(lang));
      });
    });
    document.addEventListener('click', function (e) { if (!root.contains(e.target)) close(false); });
  }
  function boot() { Array.prototype.forEach.call(document.querySelectorAll('[data-lang-switch]'), init); }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', boot); else boot();
})();
