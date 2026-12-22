(function () {
  "use strict";

  var doc = document;
  var html = doc.documentElement;

  /* Header shadow + back-to-top-ish state */
  var header = doc.querySelector(".site-header");
  function onScroll() {
    if (!header) return;
    header.classList.toggle("scrolled", window.scrollY > 12);
  }
  onScroll();
  window.addEventListener("scroll", onScroll, { passive: true });

  /* Mobile navigation */
  var toggle = doc.querySelector(".menu-toggle");
  var nav = doc.getElementById("primary-nav");
  function setMenu(open) {
    if (!toggle || !nav) return;
    nav.classList.toggle("open", open);
    toggle.setAttribute("aria-expanded", open ? "true" : "false");
    toggle.setAttribute("aria-label", open ? "Close menu" : "Open menu");
  }
  if (toggle && nav) {
    toggle.addEventListener("click", function (e) {
      e.stopPropagation();
      setMenu(!nav.classList.contains("open"));
    });
    nav.addEventListener("click", function (e) {
      if (e.target && e.target.closest && e.target.closest("a")) setMenu(false);
    });
    doc.addEventListener("click", function (e) {
      if (!nav.classList.contains("open")) return;
      if (nav.contains(e.target) || toggle.contains(e.target)) return;
      setMenu(false);
    });
    doc.addEventListener("keydown", function (e) {
      if (e.key === "Escape") setMenu(false);
    });
  }

  /* Reveal on scroll */
  var revealEls = Array.prototype.slice.call(doc.querySelectorAll(".reveal"));
  if ("IntersectionObserver" in window && revealEls.length) {
    var io = new IntersectionObserver(
      function (entries) {
        entries.forEach(function (entry) {
          if (entry.isIntersecting) {
            entry.target.classList.add("in");
            io.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.12, rootMargin: "0px 0px -40px 0px" }
    );
    revealEls.forEach(function (el) {
      io.observe(el);
    });
  } else {
    revealEls.forEach(function (el) {
      el.classList.add("in");
    });
  }

  /* Screenshot lightbox */
  var dialog = doc.querySelector(".lightbox");
  var shots = Array.prototype.slice.call(doc.querySelectorAll(".shot"));
  if (dialog && shots.length && typeof dialog.showModal === "function") {
    var lbImg = dialog.querySelector(".lightbox-img");
    var lbCaption = dialog.querySelector(".lightbox-caption");
    var lbClose = dialog.querySelector(".lb-close");

    shots.forEach(function (btn) {
      btn.addEventListener("click", function () {
        var img = btn.querySelector("img");
        var src = btn.getAttribute("data-full") || (img ? img.currentSrc || img.src : "");
        var caption = btn.getAttribute("data-caption") || "";
        if (!src) return;
        lbImg.src = src;
        lbImg.alt = img ? img.alt : caption;
        lbCaption.textContent = caption;
        dialog.showModal();
      });
    });

    function closeDialog() {
      if (dialog.open) dialog.close();
    }
    if (lbClose) lbClose.addEventListener("click", closeDialog);
    dialog.addEventListener("click", function (e) {
      if (e.target === dialog) closeDialog();
    });
    dialog.addEventListener("close", function () {
      lbImg.removeAttribute("src");
    });
  }

  /* Subtle stagger for grids */
  ["features-grid", "sites-grid", "shots-grid", "download-grid", "steps"].forEach(function (cls) {
    var wrap = doc.querySelector("." + cls);
    if (!wrap) return;
    Array.prototype.slice.call(wrap.children).forEach(function (child, i) {
      if (child.classList.contains("reveal")) {
        child.style.setProperty("--d", Math.min(i, 5) * 0.06 + "s");
      }
    });
  });

  /* Mark current page language link as active (a11y) */
  if (html.lang) {
    doc.querySelectorAll(".lang-switch").forEach(function (a) {
      var targetLang = a.getAttribute("hreflang");
      if (targetLang && targetLang !== html.lang) {
        a.setAttribute("aria-label", targetLang === "en" ? "Switch to English" : "نمایش نسخهٔ فارسی");
      }
    });
  }
})();
