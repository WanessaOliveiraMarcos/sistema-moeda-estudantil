# Orientações revisadas para a documentação da Release 2

Referência de código: commit `fa10948`. Revisão em 10/11/2026.

Este documento substitui as sugestões de atualização recebidas para os modelos. É um roteiro de revisão, não uma declaração de que os diagramas já foram corrigidos. Não altera código, banco ou imagens existentes. A referência de persistência são as migrações V1, V2 e V3 e as entidades Java; para comportamento acessível, conferir controllers, segurança e serviços.

## 1. Pendências de código reservadas para depois

Não apresentar estes comportamentos como implementados nos modelos do estado atual:

- **E-mail ao professor confirmando seu envio de moedas:** falta no fluxo de `MoedaService.enviar`. O aluno já recebe uma mensagem. O e-mail ao professor em transferências entre colegas tem outra finalidade.
- **Crédito de semestres sem consulta:** `ProfessorService.saldoDoSemestre` soma 1.000 moedas à última sobra apenas ao criar o registro do semestre atual. Não recupera créditos de semestres intermediários sem registro. O requisito é receber a cada semestre; não é obrigatório usar um agendador ou criar outra tabela para atendê-lo.

Divergências entre histórias e código, para decisão posterior de escopo, sem assumir implementação futura:

- US04/US05 e US07 descrevem edição/exclusão da própria conta; há métodos de serviço, mas faltam fluxos web acessíveis.
- US06 exige CNPJ, ausente do código e não exigido explicitamente pelo LAB4. A recomendação documental é retirar esse critério do escopo atual, mantendo eventual expansão como pendência.
- US10/US14 pedem créditos semestrais como movimentos do extrato. O código mostra resumo semestral e saldo, mas lista somente envios no histórico do professor. Manter a diferença explícita até decidir se o critério será implementado ou revisto; o LAB4 não exige expressamente esse lançamento no extrato.

## 2. Casos de uso

### Atores e funcionalidades atuais

- **Usuário:** autenticar e encerrar sessão. Aluno, Professor, EmpresaParceira e Administrador podem ser especializações desse ator para os comportamentos comuns.
- **Visitante:** autocadastrar aluno ou empresa. Não colocar cadastro como comportamento herdado por todos os perfis: professor é pré-cadastrado e administrador não possui autocadastro.
- **Aluno:** consultar extrato; visualizar vantagens; resgatar vantagem; consultar suas turmas e opções de matrícula; matricular-se; solicitar transferência para colega e acompanhar pedidos.
- **Professor:** consultar saldo/extrato; consultar alunos das próprias turmas; enviar moedas; criar e consultar suas turmas; gerenciar critérios de transferência; consultar pedidos e aprovar ou recusar transferências entre alunos.
- **EmpresaParceira:** cadastrar, listar, editar e excluir suas vantagens; consultar resgates de suas vantagens.
- **Administrador:** cadastrar instituição com cursos, departamentos e professores; consultar instituições, professores, alunos e empresas.

Pode-se separar um diagrama central do LAB4 e outro das extensões implementadas, desde que o escopo de cada figura esteja explícito.

### Correções nas sugestões anteriores

- Não criar ator temporal ou agendador: ele não existe. O crédito é calculado sob demanda por `ProfessorService`, em consultas e operações que precisam do saldo. Pode ser descrito como regra interna, sem um caso de uso independente.
- Receber moedas é consequência de Enviar moedas; não exige uma operação iniciada pelo aluno. Se mantido como objetivo do aluno, explicar a participação passiva.
- Notificação de recebimento integra o envio; notificações para aluno e empresa integram o resgate. Usar `include` somente se houver interesse em decompor esses comportamentos obrigatórios, com seta do caso principal para o incluído. Não usar `extend` para sugerir que são opcionais.
- No estado atual, Enviar moedas inclui apenas a notificação do aluno. Registrar a confirmação ao professor como requisito pendente, sem desenhá-la como pronta.
- Diferenciar a publicação da notificação da entrega SMTP: mensagens são processadas após commit, de forma assíncrona, e podem falhar sem desfazer a operação financeira.
- Login pode ser uma precondição dos casos protegidos; não é necessário repetir `include Realizar Login` em todos eles.
- Não incluir validação/consumo de cupom pela empresa: existe consulta dos resgates e conferência pelo código, sem essa operação.

## 3. DER relacional

Atualizar o desenho a partir das migrações existentes, sem propor comandos ALTER TABLE. Nomes abaixo são os efetivamente usados.

| Tabela | Conteúdo e restrições relevantes |
| --- | --- |
| `usuario` | `id`, `email` único e `senha` (hash BCrypt). Não possui coluna `nome` nem `perfil`. |
| `aluno` | Mesmo ID de usuário; nome, CPF único, RG, endereço, `instituicao_id`, `curso_id`, `saldo_moedas` inteiro, inicialmente zero e não negativo. |
| `professor` | Mesmo ID de usuário; nome, CPF único e `departamento_id`. Sem saldo diretamente nessa tabela. |
| `empresa_parceira` | Mesmo ID de usuário; nome, responsável, telefone e endereço. E-mail e senha vêm de usuário. Sem CNPJ. |
| `administrador` | Mesmo ID de usuário e nome. |
| `instituicao` | Nome e endereço. |
| `curso` | Nome, semestres e instituição. |
| `departamento` | Nome e instituição. |
| `saldo_moedas_professor` | Professor, semestre textual `AAAA/S`, valor inicial e final inteiros; unicidade `(professor_id, semestre)` e saldo final não negativo. |
| `transacao_moedas` | Professor, aluno, valor inteiro positivo, motivo e data/hora. Representa envio professor → aluno. |
| `vantagem` | Empresa, nome, descrição, foto e valor inteiro positivo. Foto é caminho relativo ao armazenamento local. |
| `troca_vantagem` | Aluno, vantagem, valor pago, código único e data/hora. É o resgate; não possui FK para `transacao_moedas`. |
| `turma` | Professor, nome e semestre. |
| `matricula` | Associação aluno/turma, com chave primária composta `(turma_id, aluno_id)`. |
| `criterio_troca` | Turma, descrição e valor máximo positivo. |
| `transferencia_aluno` | Turma, aluno remetente, aluno destinatário, critério, valor, mensagem opcional, status, data/hora, data da decisão e motivo de recusa. |

Não adicionar `tipo_transacao`, tabela genérica de lançamentos, `credito_semestral`, `resgate` ou vínculo entre resgate e transação apenas por sugestão. São alternativas de projeto, não a implementação atual. Não duplicar instituição no professor: o vínculo via departamento é explícito e suficiente.

Moedas são `INT`, não `DECIMAL(10,2)`. Não transformar caminhos de foto em URLs externas. Representar a herança JOINED por PKs das especializações que também são FKs para `usuario`.

## 4. Diagrama de classes

Usar os nomes reais: `TransacaoMoedas`, `TrocaVantagem` e `SaldoMoedasProfessor`, em vez de inventar `Transacao`, `Resgate` e `CreditoSemestral` como classes adicionais.

- `Usuario` é abstrata: `id`, `email`, `senha`; declara `getNome()` e `getPerfil()` abstratos. O nome é atributo das subclasses, não campo persistido na superclasse; perfil é calculado, não coluna.
- Representar `Administrador` na herança, além de `Aluno`, `Professor` e `EmpresaParceira`.
- `Aluno` tem `saldoMoedas: Integer`, CPF, RG, endereço, instituição e curso.
- `Professor` tem CPF e departamento; seu saldo está em `SaldoMoedasProfessor`.
- `EmpresaParceira` tem responsável, telefone e endereço, sem CNPJ.
- Incluir `Curso`, `Departamento`, `Instituicao`, `SaldoMoedasProfessor`, `TransacaoMoedas`, `Vantagem` e `TrocaVantagem`.
- Incluir, em figura complementar se necessário, `Turma`, `CriterioTroca`, `TransferenciaAluno` e `StatusTransferencia` (`PENDENTE`, `APROVADA`, `RECUSADA`).

### Associações e multiplicidades

Em cada linha abaixo, uma instância à direita pertence a exatamente uma instância à esquerda; à esquerda pode haver zero ou várias instâncias relacionadas à direita:

- Instituicao `1` — `0..*` Curso, Departamento e Aluno.
- Curso `1` — `0..*` Aluno.
- Departamento `1` — `0..*` Professor.
- Professor `1` — `0..*` SaldoMoedasProfessor, TransacaoMoedas e Turma.
- Aluno `1` — `0..*` TransacaoMoedas e TrocaVantagem.
- EmpresaParceira `1` — `0..*` Vantagem, corrigindo o mínimo atual de uma vantagem.
- Vantagem `1` — `0..*` TrocaVantagem.
- Turma `1` — `0..*` CriterioTroca e TransferenciaAluno.
- CriterioTroca `1` — `0..*` TransferenciaAluno.
- Aluno `1` — `0..*` TransferenciaAluno, em duas associações distintas: remetente e destinatário.
- Aluno e Turma: muitos para muitos, materializado por `matricula`; limite de 40 alunos por turma é regra da aplicação.

Não inverter multiplicidades em TransacaoMoedas: cada envio tem um professor e um aluno, e ambos podem participar de vários envios.

Não atribuir `enviarMoedas`, `resgatarVantagem` ou `cadastrarVantagem` às entidades: essas operações estão nos serviços. Um diagrama de domínio pode omitir serviços; um diagrama de projeto pode mostrá-los separadamente com operações reais.

## 5. Componentes e arquitetura

Representar a aplicação como monólito Spring MVC organizado em camadas, sem sugerir microsserviços ou módulos externos inexistentes:

1. Interface web: templates Thymeleaf, CSS e JavaScript.
2. Controllers MVC e segurança: Spring Security, `SecurityConfig`, `UsuarioDetailsService` e principal `UsuarioLogado`.
3. Serviços de negócio: cadastro/instituições, moedas, extratos, vantagens, resgates, turmas e transferências entre alunos.
4. Repositórios Spring Data JPA e entidades, com persistência MySQL e migrações Flyway.
5. Notificações: evento `Email`, `EmailService`, processamento assíncrono após commit, `JavaMailSender` e servidor SMTP. No ambiente padrão, Mailpit captura mensagens localmente.
6. Armazenamento: `StorageService`, sistema de arquivos local e disponibilização de fotos por `/storage/**`.

O crédito semestral é responsabilidade de `ProfessorService`, não um serviço separado existente. O resgate tem `ResgateService`. O armazenamento local não deve ser desenhado como serviço cloud. Interfaces como `IAutenticacao` e `ITransacao` do diagrama antigo podem ser contratos conceituais, mas não devem parecer interfaces Java implementadas se não existem.

## 6. MER conceitual

- Preservar generalização de usuário e representar administrador se o escopo for o sistema inteiro.
- Incluir curso e saldo semestral do professor, além dos vínculos institucionais.
- Representar Troca de Vantagem, com código, valor pago e data/hora, ligada a Aluno e Vantagem.
- Manter separados envio professor → aluno, troca de vantagem e transferência entre alunos. Não unificar tudo em uma transação genérica que não existe no código.
- Incluir turmas, matrícula, critérios e transferências entre colegas no modelo completo.
- Usar termos do domínio, sem FKs ou tipos SQL. No MER, a nomenclatura pode ser mais legível, desde que haja correspondência clara com as entidades reais.
- Preferir “vincula-se a” no vínculo direto aluno/instituição; matrícula em turma é outro relacionamento, com significado específico.

## 7. Histórias de usuário

Não manter as 19 histórias como se descrevessem integralmente o sistema atual. Elas contêm requisitos não implementados e omitem extensões já existentes.

| História | Revisão documental coerente |
| --- | --- |
| US01/US02 | Incluir administrador e suas permissões. Explicar que login, autocadastro e recursos públicos são exceções à autenticação. |
| US04/US05 | Marcar edição/exclusão da conta do aluno como não implementadas na interface. |
| US06 | Retirar CNPJ do escopo atual; documentar nome, responsável, e-mail, senha, telefone e endereço. |
| US07 | Marcar edição/exclusão da conta da empresa como não implementadas na interface. |
| US08/US09 | Registrar foto obrigatória no cadastro e opcional na edição, mantendo a anterior; empresa gerencia apenas suas vantagens. |
| US10 | Documentar unicidade professor/semestre e crédito sob demanda. Marcar recuperação de semestres intermediários como pendência, sem declarar agendamento. |
| US11 | Substituir apenas “mesma instituição” por “aluno matriculado em uma turma do professor”. Incluir atomicidade e confirmação ao professor como critério ainda pendente. |
| US12 | Manter e-mail do aluno; distinguir envio solicitado de entrega efetiva. |
| US13 | Explicar carga inicial e cadastro administrativo da instituição com sua lista de professores. |
| US14 | Distinguir resumo semestral de lançamentos financeiros. Créditos não aparecem como movimentos atualmente. |
| US15 | Incluir transferências aprovadas entre colegas, além dos recebimentos de professores e resgates. |
| US17 | Registrar atomicidade, bloqueio do saldo, código único e preservação do valor pago. |
| US18/US19 | Manter mesmo código nos e-mails do aluno e da empresa; envio assíncrono após commit. |

Acrescentar histórias das funcionalidades já implementadas: cadastro de instituição pelo administrador; consultas administrativas; criação/consulta de turmas; matrícula; gerenciamento de critérios; solicitação e acompanhamento de transferências entre colegas; aprovação/recusa pelo professor; consulta de resgates pela empresa. Isso documenta extensões existentes, não novas obrigações do LAB4.

## 8. Diagramas de sequência

Ainda não localizados no repositório. O LAB4 pede um por caso de uso na Sprint 2 e um geral na Sprint 3; não garantir que só dois diagramas individuais cumpram toda a exigência. Cobrir os casos da Release 2 e as extensões em figuras separadas quando necessário.

### Participantes reais dos fluxos centrais

| Fluxo | Participantes principais |
| --- | --- |
| Enviar moedas | Professor, tela, `MoedaController`, `MoedaService`, `ProfessorService`, repositórios de turma/aluno/saldo/transação, publicação de `Email`, `EmailService` e SMTP. |
| Extrato do professor | Professor, `ExtratoController`, `ProfessorService`, `ExtratoService`, repositórios de saldo e transações, template `extrato`. |
| Extrato do aluno | Aluno, `ExtratoController`, `AlunoService`, `ExtratoService`, repositórios de transações, trocas e transferências, template `extrato`. |
| Cadastrar vantagem | Empresa, `VantagemController`, `VantagemService`, `EmpresaParceiraService`, `StorageService`, repositório de vantagens e armazenamento local. |
| Listar vantagens | Aluno, `CatalogoController`, `VantagemService`, `EmpresaParceiraService`, repositórios e template do catálogo. O saldo exibido é fornecido também pelo advice do usuário logado. |
| Resgatar vantagem | Aluno, `CatalogoController`, `ResgateService`, repositórios de aluno/vantagem/troca, publicação de dois eventos `Email`, `EmailService` e SMTP. |

### Ordem correta do resgate atual

1. Obter aluno autenticado e abrir a transação do serviço.
2. Buscar aluno com bloqueio de escrita e consultar vantagem.
3. Verificar saldo; em insuficiência, lançar erro e não confirmar débito/resgate.
4. Debitar saldo, construir `TrocaVantagem`, copiar valor pago e gerar código, verificando existência.
5. Salvar troca e publicar eventos dos dois e-mails dentro da transação.
6. Confirmar transação. Somente após commit, o listener processa as notificações de forma assíncrona.
7. Controller redireciona para extrato. A conclusão da entrega SMTP não é precondição desse redirecionamento.

O exemplo recebido colocava etapas em ordem diferente: no código, o código do cupom é gerado antes de salvar a troca, e os eventos são publicados antes do commit; o envio SMTP é posterior. Falha SMTP gera log, não rollback, e não há retentativa persistida.

O diagrama geral deve mostrar a visão integrada da Release 2, podendo referenciar sequências individuais de envio, extrato, cadastro/listagem e resgate. Não assumir que “geral” significa somente o resgate; delimitar essa escolha caso seja orientação específica da disciplina.

## 9. Ordem e checklist da revisão

- [ ] Preservar as versões anteriores e identificar a versão revisada e seu commit de referência.
- [ ] Atualizar MER e DER com as entidades reais, incluindo extensões implementadas.
- [ ] Corrigir classes, tipos, atributos e multiplicidades.
- [ ] Revisar casos de uso e histórias, distinguindo implementado de pendente.
- [ ] Atualizar componentes com camadas, SMTP e armazenamento local.
- [ ] Criar sequências dos casos de uso e sequência geral, respeitando transações e eventos.
- [ ] Conferir correspondência entre todas as figuras e o código.
- [ ] Preparar comparação das versões para apresentação, sem declarar requisitos pendentes como concluídos.

Não é necessário reformular a arquitetura financeira para atualizar os documentos. A revisão deve explicar a solução existente e suas limitações.
