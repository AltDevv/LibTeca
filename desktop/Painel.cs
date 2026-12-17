using System;
using System.ComponentModel;
using System.Diagnostics;
using System.IO;
using System.Net;
using System.Reflection;
using System.Runtime.InteropServices;
using System.Threading.Tasks;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using System.Windows.Markup;
using System.Windows.Media;
using System.Windows.Shapes;
using System.Windows.Threading;
using Path = System.IO.Path;

[assembly: AssemblyProduct("LibTeca")]
[assembly: AssemblyVersion("1.0.0.0")]

internal sealed class Painel
{
    private readonly string home = Path.Combine(Environment.GetEnvironmentVariable("LOCALAPPDATA"), "LibTeca");
    private readonly string app = AppDomain.CurrentDomain.BaseDirectory;
    private readonly Window window;
    private readonly DispatcherTimer timer = new DispatcherTimer { Interval = TimeSpan.FromSeconds(2) };
    private readonly int port;
    private Process server;
    private bool ready, probing, closing, opened;
    private DateTime feedbackUntil;

    private string Url { get { return "http://localhost:" + port; } }
    private string Code { get { return Path.Combine(home, "data", "instalacao.codigo"); } }

    [STAThread]
    public static void Main()
    {
        try
        {
            var application = new Application();
            application.Run(new Painel().window);
        }
        catch (Exception ex)
        {
            MessageBox.Show("Não foi possível abrir o painel. " + ex.GetBaseException().Message, "LibTeca");
        }
    }

    private T Get<T>(string name) where T : FrameworkElement { return (T)window.FindName(name); }

    private Painel()
    {
        using (var stream = Assembly.GetExecutingAssembly().GetManifestResourceStream("Painel.xaml"))
            window = (Window)XamlReader.Load(stream);

        string configured = Environment.GetEnvironmentVariable("LIBTECA_DESKTOP_PORT") ?? "8080";
        if (!int.TryParse(configured, out port) || port < 1 || port > 65535)
            throw new ArgumentException("Use uma porta entre 1 e 65535 em LIBTECA_DESKTOP_PORT.");

        Get<TextBlock>("Url").Text = Url;
        Get<FrameworkElement>("Setup").Visibility = Visibility.Collapsed;
        Get<FrameworkElement>("Header").MouseLeftButtonDown += (s, e) => window.DragMove();
        Get<Button>("Minimize").Click += (s, e) => window.WindowState = WindowState.Minimized;
        Get<Button>("ClosePanel").Click += (s, e) => window.Close();
        Get<Button>("Cancel").Click += (s, e) => Confirm(false);
        Get<Button>("Stop").Click += (s, e) => Stop();
        Get<Button>("Address").Click += (s, e) => Copy(false);
        Get<Button>("CopyCode").Click += (s, e) => Copy(true);
        Get<Button>("Folder").Click += (s, e) => Launch(home, "");
        Get<Button>("Open").Click += (s, e) => {
            if (server == null) Start();
            else Browser();
        };
        window.KeyDown += (s, e) => { if (e.Key == Key.Escape) Confirm(false); };
        window.Closing += (s, e) => {
            if (server == null) return;
            e.Cancel = true;
            if (!closing) Confirm(true);
        };
        timer.Tick += (s, e) => Update();
        window.ContentRendered += (s, e) => Start();
    }

    private void Confirm(bool show)
    {
        Get<StackPanel>("MainPanel").IsEnabled = !show;
        Get<Border>("Confirm").Visibility = show ? Visibility.Visible : Visibility.Collapsed;
        if (show) Get<Button>("Cancel").Focus();
        else Get<Button>("Minimize").Focus();
    }

    private void State(string status, string color, string hint, bool online)
    {
        Get<TextBlock>("Status").Text = status;
        Get<Ellipse>("Dot").Fill = (Brush)new BrushConverter().ConvertFromString(color);
        Get<TextBlock>("OpenText").Text = server == null ? "Tentar novamente" : "Abrir biblioteca";
        Get<Button>("Open").IsEnabled = !closing && (online || server == null);
        Get<FrameworkElement>("Setup").Visibility = online && File.Exists(Code) ? Visibility.Visible : Visibility.Collapsed;

        if (DateTime.UtcNow >= feedbackUntil || !online) Get<TextBlock>("Hint").Text = hint;
    }

    private void Start()
    {
        if (server != null || closing) return;
        var info = new ProcessStartInfo(Path.Combine(app, "runtime", "bin", "java.exe"), "-jar app/libteca.jar") {
            WorkingDirectory = app, UseShellExecute = false, CreateNoWindow = true,
            RedirectStandardInput = true, RedirectStandardOutput = true, RedirectStandardError = true
        };
        info.EnvironmentVariables["LIBTECA_DESKTOP_PORT"] = port.ToString();
        var child = new Process { StartInfo = info, EnableRaisingEvents = true };
        server = child;
        ready = false;
        opened = false;
        State("Iniciando…", "#F3C975", "Preparando o acesso à biblioteca…", false);
        child.Exited += (s, e) => window.Dispatcher.BeginInvoke(new Action(() => Exited(child)));
        child.OutputDataReceived += (s, e) => {
            if (e.Data == "LIBTECA_DESKTOP_READY")
                window.Dispatcher.BeginInvoke(new Action(() => {
                    if (server == child && !closing) { ready = true; Update(); }
                }));
        };
        try
        {
            child.Start();
            child.BeginOutputReadLine();
            child.BeginErrorReadLine();
            timer.Start();
        }
        catch (Win32Exception)
        {
            server = null;
            child.Dispose();
            State("Servidor offline", "#FF967A", "Java indisponível. Reinstale o aplicativo com a pasta runtime.", false);
        }
    }

    private void Exited(Process child)
    {
        if (child != server) return;
        timer.Stop();
        int code = child.ExitCode;
        server = null;
        child.Dispose();
        if (closing) { window.Close(); return; }
        Confirm(false);
        string hint = code == 20 ? "O LibTeca já está aberto. Confira a barra de tarefas." :
            code == 21 ? "Porta " + port + " ocupada. Feche o outro servidor e tente novamente." :
            "Confira a conexão com o banco e o arquivo logs/libteca.log.";
        State("Servidor offline", "#FF967A", hint, false);
    }

    // O Spring reinicia a aplicação dentro do mesmo processo após a escolha do banco.
    private async void Update()
    {
        if (probing || closing || !ready || server == null) return;
        probing = true;
        var current = server;
        bool online = await Task.Run(() => {
            var request = WebRequest.CreateHttp("http://127.0.0.1:" + port + "/api/biblioteca");
            request.Timeout = 1800;
            request.Proxy = null;
            request.AllowAutoRedirect = false;
            try
            {
                using (var result = (HttpWebResponse)request.GetResponse())
                    return result.StatusCode == HttpStatusCode.OK;
            }
            catch (WebException error)
            {
                if (error.Response != null) error.Response.Dispose();
                return false;
            }
        });
        probing = false;
        if (current != server || closing || current.HasExited) return;
        if (!online)
        {
            State("Reconectando…", "#F3C975", "Aguardando o servidor responder…", false);
            return;
        }
        State("Servidor online", "#8BE1A1", "Você pode minimizar o painel sem interromper o acesso.", true);
        if (opened) return;
        opened = true;
        if (Environment.GetEnvironmentVariable("LIBTECA_DESKTOP_MANUAL") != "1") Browser();
    }

    private void Stop()
    {
        closing = true;
        timer.Stop();
        Confirm(false);
        State("Encerrando…", "#F3C975", "Aguarde o encerramento seguro do servidor.", false);
        try { server.StandardInput.Close(); }
        catch (IOException) { /* O processo já fechou a entrada. */ }
    }

    private void Feedback(string text)
    {
        feedbackUntil = DateTime.UtcNow.AddSeconds(3);
        Get<TextBlock>("Hint").Text = text;
    }

    private void Copy(bool code)
    {
        try
        {
            Clipboard.SetText(code ? File.ReadAllText(Code).Trim() : Url);
            Feedback(code ? "Código copiado. Cole na tela de instalação." : "Endereço local copiado.");
        }
        catch (Exception ex)
        {
            if (!(ex is IOException || ex is UnauthorizedAccessException || ex is ExternalException)) throw;
            Feedback("Não foi possível copiar. Tente novamente.");
        }
    }

    private void Browser()
    {
        foreach (string key in new [] { "ProgramFiles(x86)", "ProgramFiles" })
        {
            string folder = Environment.GetEnvironmentVariable(key);
            if (String.IsNullOrEmpty(folder)) continue;
            string edge = Path.Combine(folder, @"Microsoft\Edge\Application\msedge.exe");
            if (File.Exists(edge) && Launch(edge, "--app=" + Url)) return;
        }
        Launch(Url, "");
    }

    private bool Launch(string target, string args)
    {
        try
        {
            using (Process.Start(new ProcessStartInfo(target, args) { UseShellExecute = true })) { }
            return true;
        }
        catch (Win32Exception)
        {
            Feedback(target == home ? "Abra " + home : "Acesse " + Url + " pelo navegador.");
            return false;
        }
    }
}

