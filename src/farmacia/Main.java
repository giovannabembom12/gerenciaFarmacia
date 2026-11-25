package farmacia;

import javax.swing.SwingUtilities;

import farmacia.model.Usuario;
import farmacia.util.Sessao;
import farmacia.util.Tema;
import farmacia.view.JanelaPrincipal;
import farmacia.view.TelaLogin;

/**
 * Ponto de entrada do Sistema de Gestão de Farmácias.
 * 
 * @author Giovanna Bembom da Silva Bandeira (giovanna.bembom@icomp.ufam.edu.br)
 * 
 * Fluxo: tela de login, janela principal e, ao sair, volta ao login.
 */
public class Main {

    /**
     * Inicia o sistema.
     */
    public static void main(String[] args) {
        Tema.aplicar();
        SwingUtilities.invokeLater(Main::mostrarLogin);
    }

    /**
     * Abre a tela de login. Quando as credenciais forem válidas, abre a janela principal.
     */
    public static void mostrarLogin() {
        new TelaLogin(Main::abrirSistema).setVisible(true);
    }

    private static void abrirSistema(Usuario usuario) {
        Sessao.iniciar(usuario);
        new JanelaPrincipal(usuario, () -> {
            Sessao.encerrar();
            mostrarLogin();
        }).setVisible(true);
    }
}