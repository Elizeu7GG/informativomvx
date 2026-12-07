'use strict';

const scenes = Array.from(document.querySelectorAll('.scene'));
const byId = id => document.getElementById(id);
const main = document.querySelector('main');
const ponte = window.AndroidGibi || null;
const last = scenes.length;
const key = 'mvx.gibi.8h47.v1';
let stored = {};
try { stored = JSON.parse(localStorage.getItem(key) || '{}') || {}; } catch {}
let page = Number.isInteger(stored.page) ? Math.min(last, Math.max(0, stored.page)) : 0;
let size = ['1', '1.2', '1.4'].includes(stored.size) ? stored.size : '1';
let answer = ['A', 'B', 'C'].includes(stored.answer) ? stored.answer : '';
let offset = Number.isFinite(stored.offset) ? Math.max(0, stored.offset) : 0;
let note = typeof stored.note === 'string' ? stored.note.slice(0, 300) : '';
const answers = {
  A: 'Tente de novo. Quem enviou a mensagem também pode responder a ela. Como confirmar fora do e-mail?',
  B: 'Correto. O número do diretório é um canal independente para confirmar o pedido antes de pagar.',
  C: 'Tente de novo. Um nome e uma assinatura podem ser copiados. Qual contato já é conhecido pela equipe?'
};

function save() {
  try {
    localStorage.setItem(key, JSON.stringify({ page, size, answer, offset, note }));
    return true;
  } catch { return false; }
}
function display(focusTitle) {
  scenes.forEach((scene, i) => { scene.hidden = i !== page; });
  const done = page === last;
  byId('finished').hidden = !done;
  document.documentElement.dataset.size = size;
  byId('prev').disabled = page === 0;
  byId('next').textContent = done ? 'Reler' : page === last - 1 ? 'Concluir' : 'Próxima';
  byId('progress').textContent = done ? 'Concluído' : (page + 1) + ' de ' + last;
  byId('meter-fill').style.width = (Math.min(page + 1, last) / last * 100) + '%';
  if (focusTitle) (done ? byId('finished') : scenes[page]).querySelector('h1').focus({preventScroll:true});
  main.scrollTop = offset;
}
function go(target) {
  page = target;
  offset = 0;
  display(true);
  save();
}
byId('prev').addEventListener('click', () => { if (page > 0) go(page - 1); });
byId('next').addEventListener('click', () => {
  if (page === last) {
    answer = '';
    document.querySelectorAll('input[name=pix]').forEach(input => { input.checked = false; });
    byId('quiz-result').textContent = '';
    go(0);
  } else { go(page + 1); }
});
byId('scenes')?.addEventListener('change', e => go(Number(e.target.value)));
document.querySelectorAll('input[name=pix]').forEach(input => {
  input.checked = input.value === answer;
  input.addEventListener('change', () => {
    answer = input.value;
    byId('quiz-result').textContent = answers[answer];
    save();
    ponte?.responder(answer);
  });
});
byId('quiz-result').textContent = answers[answer] || '';

// Estado da questao vindo da trilha (Android): encerra tentativas,
// revela a resposta correta e libera o botao de resultado.
let trilha = null;
function aplicarTrilha() {
  const btn = byId('trilha-concluir');
  if (!btn) return;
  if (!trilha || !trilha.encerrada) { btn.hidden = true; return; }
  document.querySelectorAll('input[name=pix]').forEach(input => { input.disabled = true; });
  if (trilha.revelar && trilha.correta) {
    const input = document.querySelector('input[name=pix][value="' + trilha.correta + '"]');
    const texto = input && input.nextElementSibling ? input.nextElementSibling.textContent.trim() : '';
    if (texto) byId('quiz-result').textContent = 'Resposta correta: ' + texto;
  }
  btn.hidden = false;
}
window.trilhaGibiEstado = function (estado) { trilha = estado || null; aplicarTrilha(); };
byId('trilha-concluir').addEventListener('click', () => ponte?.concluir());
byId('note').value = note;
byId('save-note').addEventListener('click', () => {
  note = byId('note').value.trim().slice(0, 300);
  byId('note-status').textContent = save() ? 'Sugestão salva neste aparelho.' : 'O armazenamento local está indisponível.';
});
byId('note').addEventListener('input', () => { byId('note-status').textContent = ''; });
let timer;
function rememberScroll() { clearTimeout(timer); offset = main.scrollTop; save(); }
main.addEventListener('scroll', () => {
  clearTimeout(timer);
  timer = setTimeout(rememberScroll, 110);
}, { passive:true });
document.addEventListener('visibilitychange', () => { if (document.hidden) rememberScroll(); });
window.addEventListener('pagehide', rememberScroll);
display(false);
ponte?.pronto();
