package com.libteca.service;

import com.libteca.dto.livro.*;
import com.libteca.entity.*;
import com.libteca.filter.LivroFiltro;
import com.libteca.handler.livro.exception.*;
import com.libteca.mapper.LivroMapper;
import com.libteca.repository.*;
import com.libteca.specification.LivroSpecification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class LivroService {
    private static final Sort ORDEM_ACERVO = Sort.by(Sort.Order.desc("destaque"),
            Sort.Order.asc("titulo"), Sort.Order.asc("id"));

    private final BibliotecaRepository bibliotecaRepository;
    private final LivroMapper livroMapper;
    private final LivroRepository livroRepository;
    private final AutorRepository autorRepository;
    private final CategoriaRepository categoriaRepository;
    private final EditoraRepository editoraRepository;
    private final FuncionarioService funcionarioService;
    private final ExemplarRepository exemplarRepository;

    public LivroService(LivroRepository livroRepository, LivroMapper livroMapper, AutorRepository autorRepository,
                        CategoriaRepository categoriaRepository, EditoraRepository editoraRepository,
                        FuncionarioService funcionarioService, BibliotecaRepository bibliotecaRepository,
                        ExemplarRepository exemplarRepository) {
        this.exemplarRepository = exemplarRepository;
        this.bibliotecaRepository = bibliotecaRepository;
        this.livroRepository = livroRepository;
        this.livroMapper = livroMapper;
        this.autorRepository = autorRepository;
        this.categoriaRepository = categoriaRepository;
        this.editoraRepository = editoraRepository;
        this.funcionarioService = funcionarioService;
    }

    public Page<LivroResponse> listarTodos(Pageable pageable) {
        return livroRepository.findAll(pageable).map(livroMapper::toResponse);
    }

    private Livro montarLivro(LivroRequest request, Funcionario funcionario) {
        LinkedHashSet<Autor> autores = new LinkedHashSet<>();
        for (Long id : request.autoresIds()) {
            autores.add(autorRepository.findById(id)
                    .orElseThrow(() -> new AutorNaoEncontradoException("Autor não encontrado: " + id)));
        }
        LinkedHashSet<Categoria> categorias = new LinkedHashSet<>();
        for (Long id : request.categoriasIds()) {
            categorias.add(categoriaRepository.findById(id)
                    .orElseThrow(() -> new CategoriaNaoEncontradaException("Categoria não encontrada: " + id)));
        }
        Editora editora = editoraRepository.findById(request.editoraId())
                .orElseThrow(() -> new EditoraNaoEncontradaException("Editora não encontrada"));
        Livro livro = livroMapper.toEntity(request, autores, categorias, editora, funcionario);
        return livro;
    }

    public LivroResponse adicionarLivro(LivroRequest request) {
        bibliotecaRepository.bloquear();
        Livro salvo = livroRepository.save(montarLivro(request, funcionarioService.buscarAtivo(request.funcionarioId())));
        bibliotecaRepository.iniciarAcervo();
        aplicarBanner(salvo.getId(),request.banner());
        return livroMapper.toResponse(salvo);
    }

    public LivroResponse atualizarLivro(Long id, LivroRequest request) {
        if(request.banner()!=null)bibliotecaRepository.bloquear();
        Livro livro = livroRepository.findById(id)
                .orElseThrow(() -> new LivroNaoEncontradoException("Livro não encontrado"));
        Livro dados = montarLivro(request, livro.getFuncionario());
        livro.setIsbn(dados.getIsbn()); livro.setSinopse(dados.getSinopse());
        if(request.destaque()!=null)livro.setDestaque(dados.getDestaque());
        livro.setTitulo(dados.getTitulo()); livro.setCapa(dados.getCapa());
        livro.setNumeroDePaginas(dados.getNumeroDePaginas()); livro.setDataLancamento(dados.getDataLancamento());
        livro.setEditora(dados.getEditora());
        if (request.limiteReservas() != null) livro.setLimiteReservas(dados.getLimiteReservas());
        livro.getAutores().clear(); livro.getAutores().addAll(dados.getAutores());
        livro.getCategorias().clear(); livro.getCategorias().addAll(dados.getCategorias());
        aplicarBanner(id,request.banner());
        return livroMapper.toResponse(livroRepository.save(livro));
    }

    public LivroResponse mostrarLivro(Long id) {
        Livro livro = livroRepository.findById(id)
                .orElseThrow(() -> new LivroNaoEncontradoException("Livro não encontrado"));
        return livroMapper.toResponse(livro);
    }

    public void apagarLivro(Long id) {
        bibliotecaRepository.bloquear();
        Livro livro = livroRepository.findById(id)
                .orElseThrow(() -> new LivroNaoEncontradoException("Livro não encontrado"));
        if (exemplarRepository.countByLivroId(id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Este livro possui exemplares vinculados e não pode ser excluído.");
        }
        livroRepository.delete(livro);
        livroRepository.flush();
        var biblioteca = bibliotecaRepository.findById(1L).orElseThrow();
        if (id.equals(biblioteca.getBannerLivroId())) biblioteca.setBannerLivroId(null);
        biblioteca.setLivrosInicio(biblioteca.getLivrosInicio().stream().filter(item -> !item.equals(id)).toList());
    }

    public void apagarTodos() {
        bibliotecaRepository.bloquear();
        livroRepository.deleteAll();
        livroRepository.flush();
        var biblioteca = bibliotecaRepository.findById(1L).orElseThrow();
        biblioteca.setBannerLivroId(null);
        biblioteca.setLivrosInicio(List.of());
    }

    public Page<LivroResponse> buscar(LivroFiltro filtro, Pageable pageable) {
        if(Boolean.TRUE.equals(filtro.getNovidades()))
            pageable=org.springframework.data.domain.PageRequest.of(pageable.getPageNumber(),pageable.getPageSize(),org.springframework.data.domain.Sort.by(
                org.springframework.data.domain.Sort.Order.desc("dataLancamento"),org.springframework.data.domain.Sort.Order.desc("id")));
        else if(pageable.getSort().isUnsorted())
            pageable=PageRequest.of(pageable.getPageNumber(),pageable.getPageSize(),ORDEM_ACERVO);
        return livroRepository.findAll(LivroSpecification.comFiltro(filtro), pageable).map(livroMapper::toResponse);
    }

    public void salvarInicio(InicioRequest pedido) {
        var ids = new LinkedHashSet<>(pedido.livrosInicio());
        if (ids.size() != pedido.livrosInicio().size())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione cada livro da lista apenas uma vez.");
        if (pedido.bannerLivroId() != null) ids.add(pedido.bannerLivroId());
        bibliotecaRepository.bloquear();
        if (livroRepository.findAllById(ids).size() != ids.size())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Um livro selecionado não está mais no acervo. Atualize a página.");
        var biblioteca = bibliotecaRepository.findById(1L).orElseThrow();
        biblioteca.setBannerLivroId(pedido.bannerLivroId());
        biblioteca.setLivrosInicio(List.copyOf(pedido.livrosInicio()));
    }

    @Transactional(readOnly = true)
    public InicioResponse inicio() {
        var biblioteca = bibliotecaRepository.findById(1L).orElseThrow();
        var ids = biblioteca.getLivrosInicio();
        var porId = livroRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Livro::getId, livro -> livro));
        // A consulta por IDs não preserva a ordem escolhida pela equipe.
        var grade = new LinkedHashMap<Long, Livro>();
        for (Long id : ids) {
            if (porId.containsKey(id) && grade.size() < InicioRequest.LIMITE) grade.put(id, porId.get(id));
        }
        int fixados = grade.size();
        if (fixados < InicioRequest.LIMITE) {
            for (Livro livro : livroRepository.findAll(PageRequest.of(0, InicioRequest.LIMITE, ORDEM_ACERVO))) {
                grade.putIfAbsent(livro.getId(), livro);
                if (grade.size() == InicioRequest.LIMITE) break;
            }
        }
        return new InicioResponse(banner(biblioteca.getBannerLivroId()),
                grade.values().stream().map(livroMapper::toResponse).toList(), fixados);
    }

    private void aplicarBanner(Long id,Boolean escolhido){
        if(escolhido==null)return;
        bibliotecaRepository.bloquear();
        var biblioteca=bibliotecaRepository.findById(1L).orElseThrow();
        if(escolhido)biblioteca.setBannerLivroId(id);
        else if(id.equals(biblioteca.getBannerLivroId()))biblioteca.setBannerLivroId(null);
    }

    @Transactional(readOnly=true)
    public LivroResponse banner(){
        return banner(bibliotecaRepository.findById(1L).orElseThrow().getBannerLivroId());
    }

    private LivroResponse banner(Long id){
        if(id!=null){var escolhido=livroRepository.findById(id);if(escolhido.isPresent())return livroMapper.toResponse(escolhido.get());}
        return livroRepository.findAll(org.springframework.data.domain.PageRequest.of(0,1,org.springframework.data.domain.Sort.by(
            org.springframework.data.domain.Sort.Order.desc("destaque"),org.springframework.data.domain.Sort.Order.desc("id"))))
            .stream().findFirst().map(livroMapper::toResponse).orElse(null);
    }
}
