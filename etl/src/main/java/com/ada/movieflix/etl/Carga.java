package com.ada.movieflix.etl;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;

/** Recarrega o DW por inteiro em uma única transação: rodar de novo não duplica nada. */
final class Carga {

    private interface Preenche<T> {
        void aplicar(PreparedStatement ps, T item) throws Exception;
    }

    private Carga() { }

    static void executar(Connection cn, Transformacao.Resultado r) throws Exception {
        cn.setAutoCommit(false);
        try {
            executarScript(cn, "/dw.sql");
            executarScript(cn, "/mart.sql");
            try (var st = cn.createStatement()) {
                st.execute("TRUNCATE dw.fato_avaliacao, dw.dim_filme, dw.dim_usuario");
            }
            inserir(cn, "INSERT INTO dw.dim_filme VALUES (?,?,?,?,?)", r.filmes(), (ps, f) -> {
                ps.setInt(1, f.id());
                ps.setString(2, f.titulo());
                ps.setString(3, f.genero());
                ps.setInt(4, f.ano());
                ps.setBigDecimal(5, f.notaImdb());
            });
            inserir(cn, "INSERT INTO dw.dim_usuario VALUES (?,?,?,?)", r.usuarios(), (ps, u) -> {
                ps.setInt(1, u.id());
                ps.setString(2, u.nome());
                ps.setInt(3, u.anoNascimento());
                ps.setString(4, u.pais());
            });
            inserir(cn, "INSERT INTO dw.fato_avaliacao VALUES (?,?,?,?,?)", r.avaliacoes(), (ps, a) -> {
                ps.setInt(1, a.filmeId());
                ps.setInt(2, a.usuarioId());
                ps.setInt(3, a.nota());
                ps.setObject(4, a.data());
                ps.setString(5, a.origem());
            });
            int rejeitadas = r.rejeicoes().values().stream().mapToInt(Integer::intValue).sum();
            inserir(cn, "INSERT INTO dw.log_carga (linhas_lidas, avaliacoes_carregadas, linhas_rejeitadas, motivos) "
                    + "VALUES (?,?,?,?)", List.of(r), (ps, x) -> {
                ps.setInt(1, x.linhasLidas());
                ps.setInt(2, x.avaliacoes().size());
                ps.setInt(3, rejeitadas);
                ps.setString(4, x.rejeicoes().toString());
            });
            cn.commit();
            System.out.println("Load: DW e Data Mart atualizados");
        } catch (Exception e) {
            cn.rollback();
            throw e;
        }
    }

    private static <T> void inserir(Connection cn, String sql, List<T> itens, Preenche<T> preenche) throws Exception {
        try (var ps = cn.prepareStatement(sql)) {
            for (T item : itens) {
                preenche.aplicar(ps, item);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void executarScript(Connection cn, String recurso) throws Exception {
        try (var in = Carga.class.getResourceAsStream(recurso); var st = cn.createStatement()) {
            st.execute(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
    }
}
