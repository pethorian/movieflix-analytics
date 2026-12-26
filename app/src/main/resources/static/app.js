const $ = (seletor) => document.querySelector(seletor);
const decimal = (valor) => valor == null ? 'sem nota' : Number(valor).toLocaleString('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

async function api(caminho, corpo) {
  const resposta = await fetch('/api' + caminho, corpo && {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(corpo),
  });
  if (!resposta.ok) throw new Error('HTTP ' + resposta.status);
  return resposta.json();
}

// colunas: [título, campo ou função, é número?]. textContent evita injeção de HTML.
function tabela(colunas, linhas) {
  const t = document.createElement('table');
  const cabecalho = t.createTHead().insertRow();
  for (const [titulo, , numero] of colunas) {
    const th = document.createElement('th');
    th.scope = 'col';
    th.textContent = titulo;
    if (numero) th.className = 'num';
    cabecalho.append(th);
  }
  const corpo = t.createTBody();
  for (const linha of linhas) {
    const tr = corpo.insertRow();
    for (const [, campo, numero] of colunas) {
      const td = tr.insertCell();
      td.textContent = typeof campo === 'function' ? campo(linha) : linha[campo];
      if (numero) td.className = 'num';
    }
  }
  return t;
}

function opcoes(select, itens, rotulo) {
  const atual = select.value;
  select.replaceChildren(...itens.map((item) => new Option(rotulo(item), item.id)));
  if (itens.some((item) => String(item.id) === atual)) select.value = atual;
}

async function carregarCatalogo() {
  const [filmes, usuarios] = await Promise.all([api('/filmes'), api('/usuarios')]);
  const form = $('#form-avaliacao');
  opcoes(form.filmeId, filmes, (f) => `${f.titulo} (${f.ano})`);
  opcoes(form.usuarioId, usuarios, (u) => u.nome);
  $('#lista-filmes').replaceChildren(filmes.length ? tabela([
    ['Título', 'titulo'], ['Gênero', 'genero'], ['Ano', 'ano', true],
    ['Nota média', (f) => decimal(f.notaMedia), true], ['Avaliações', 'avaliacoes', true],
  ], filmes) : 'Nenhum filme cadastrado ainda. Comece pelo formulário acima.');
}

function painel(titulo, conteudo, largo) {
  const div = document.createElement('div');
  div.className = largo ? 'painel largo' : 'painel';
  const h3 = document.createElement('h3');
  h3.textContent = titulo;
  const rolagem = document.createElement('div');
  rolagem.className = 'tabela';
  rolagem.append(conteudo);
  div.append(h3, rolagem);
  return div;
}

async function carregarInsights() {
  let d;
  try {
    d = await api('/insights');
  } catch {
    $('#paineis').textContent = 'O Data Mart ainda não foi carregado. Rode o ETL e atualize a página.';
    return;
  }
  const media = ['Nota média', (l) => decimal(l.nota_media), true];
  const total = ['Avaliações', 'avaliacoes', true];
  const top = document.createElement('div');
  const select = document.createElement('select');
  select.setAttribute('aria-label', 'Gênero');
  select.append(...d.generos.map((g) => new Option(g.genero)));
  const lista = document.createElement('div');
  const mostrar = () => lista.replaceChildren(tabela([['#', 'posicao'], ['Título', 'titulo'], media, total],
    d.topPorGenero.filter((l) => l.genero === select.value)));
  select.addEventListener('change', mostrar);
  mostrar();
  top.append(select, lista);

  $('#paineis').replaceChildren(
    painel('5 filmes mais populares', tabela([['Título', 'titulo'], total, media], d.maisPopulares)),
    painel('Nota média por gênero', tabela([['Gênero', 'genero'], media, total], d.generos)),
    painel('Avaliações por país', tabela([['País', 'pais'], total, ['Usuários', 'usuarios', true]], d.paises)),
    painel('Nota média por faixa etária', tabela([['Idade', 'faixa_etaria'], media, total], d.faixasEtarias)),
    painel('Top 10 por gênero (mínimo de 5 avaliações)', top, true),
  );
}

function aoEnviar(seletor, mensagem, enviar) {
  const form = $(seletor);
  form.addEventListener('submit', async (evento) => {
    evento.preventDefault();
    try {
      await enviar(Object.fromEntries(new FormData(form)));
      await carregarCatalogo();
      if (seletor !== '#form-avaliacao') form.reset();
      $('#aviso').textContent = mensagem;
    } catch (erro) {
      $('#aviso').textContent = `Não foi possível salvar (${erro.message}). Confira os dados e tente de novo.`;
    }
  });
}

aoEnviar('#form-filme', 'Filme cadastrado.', (d) => api('/filmes', { ...d, ano: Number(d.ano) }));
aoEnviar('#form-usuario', 'Usuário cadastrado.', (d) => api('/usuarios', { ...d, anoNascimento: Number(d.anoNascimento) }));
aoEnviar('#form-avaliacao', 'Avaliação enviada.', (d) =>
  api(`/filmes/${d.filmeId}/avaliacoes`, { usuarioId: Number(d.usuarioId), nota: Number(d.nota) }));

carregarCatalogo().catch(() => { $('#aviso').textContent = 'Não foi possível carregar os filmes.'; });
carregarInsights();
