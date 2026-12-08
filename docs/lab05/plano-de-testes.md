# Plano de testes — Lab 05 (Release 3)

Cobre as três funcionalidades: configurações (**Singleton**), ciclo de vida do resgate (**State**) e histórico e estorno (**Command**).

Marque a coluna **OK** conforme for testando.

## Ambiente

| O quê | Onde |
|---|---|
| Sistema | http://localhost:8080 |
| E-mails de teste | http://localhost:8026 |

Para ligar tudo, na raiz do projeto:

```bash
docker compose up -d mysql
docker start moeda-mailpit-teste
./mvnw spring-boot:run
```

Se o contêiner `moeda-mailpit-teste` não existir mais, crie com:

```bash
docker run -d --name moeda-mailpit-teste -p 127.0.0.1:1025:1025 -p 127.0.0.1:8026:8025 axllent/mailpit:v1.31.6
```

A porta usada é a 8026 porque, nesta máquina, a 8025 está ocupada pelo Mailpit de outro projeto. Em uma máquina com a 8025 livre, `docker compose up -d` basta e os e-mails ficam em http://localhost:8025.

### Logins (senha `123456`)

| Perfil | E-mail |
|---|---|
| Administrador | `admin@exemplo.com` |
| Professora | `ana.souza@exemplo.com` |
| Aluno (João) | `aluno@exemplo.com` |
| Aluna (Maria) | `aluna2@exemplo.com` |
| Empresa (Restaurante Universitário) | `empresa@exemplo.com` |

Dica: use uma janela normal e janelas anônimas de navegadores diferentes para ficar logado em mais de um perfil.

## Como ver os e-mails

1. Abra http://localhost:8026. Nenhum e-mail sai de verdade; todos caem nessa caixa.
2. Clique em uma mensagem para ler o texto. O campo **To** mostra o destinatário.
3. O envio é em segundo plano; a mensagem aparece em poucos segundos.
4. Antes de apresentar, apague as mensagens antigas pelo botão **Delete all**.

| Ação | Quem recebe | O que conferir |
|---|---|---|
| Professor envia moedas | Aluno | Valor, motivo e saldo novo |
| Aluno resgata vantagem | Aluno | Código `MOE-XXXX-XXXX` e **Válido até** |
| Aluno resgata vantagem | Empresa | O mesmo código, para conferência |

Confirmação, cancelamento, expiração e estorno **não enviam e-mail**.

## 0. Preparação

| # | Quem | Passos | Resultado esperado | OK |
|---|---|---|---|---|
| 0.1 | Admin | Em **Configurações**, confira os valores | 1000 moedas, 30 dias, limite 1000 | [ ] |
| 0.2 | Professora | Em http://localhost:8080/moedas/enviar, envie 60 moedas ao João | Envio aceito e e-mail para o João | [ ] |
| 0.3 | Admin | Abra **Operações** | O envio aparece como "Efetivada"; os resgates antigos, como "Pendente" | [ ] |

## 1. Configurações (Singleton)

| # | Quem | Passos | Resultado esperado | OK |
|---|---|---|---|---|
| 1.1 | Admin | Mude o limite por envio para 50 e a validade do cupom para 7 | "Configurações salvas" | [ ] |
| 1.2 | Professora | Envie 60 moedas ao João | Recusa: "O limite é de 50 moedas por envio" | [ ] |
| 1.3 | Admin | Salve o valor 0 em qualquer campo | Recusa: "Deve ser maior que zero" | [ ] |
| 1.4 | Aluno | Acesse http://localhost:8080/configuracoes | Acesso negado | [ ] |
| 1.5 | Admin | Mude as moedas por semestre para 1500 e cadastre uma instituição com um professor novo | Em **Professores**, o novo tem 1500; os antigos não mudam | [ ] |
| 1.6 | Admin | Desligue e ligue a aplicação, depois abra **Configurações** | Os valores alterados continuam | [ ] |

Para o 1.5, o CPF precisa ser válido e ainda não cadastrado, por exemplo `826.734.270-23`.

## 2. Ciclo do resgate (State)

| # | Quem | Passos | Resultado esperado | OK |
|---|---|---|---|---|
| 2.1 | João | Resgate "Café expresso" (resgate **A**) | "Aguardando utilização" no extrato; e-mails com validade de 7 dias | [ ] |
| 2.2 | João | Resgate "Sobremesa do dia" (resgate **B**) | Idem | [ ] |
| 2.3 | Empresa | Em **Compras**, confirme o código de A | Situação "Confirmado" | [ ] |
| 2.4 | Empresa | Confirme o código de A de novo | Recusa: não é possível confirmar um resgate "Confirmado" | [ ] |
| 2.5 | João | Veja A no extrato | Sem botão **Cancelar** | [ ] |
| 2.6 | João | Cancele B | "Cancelado", moedas de volta e linha "Devolução" | [ ] |
| 2.7 | Empresa | Confirme o código de B | Recusa: resgate "Cancelado" | [ ] |
| 2.8 | Empresa | Digite um código que não existe | "Código não encontrado" | [ ] |

## 3. Histórico e estorno (Command)

| # | Quem | Passos | Resultado esperado | OK |
|---|---|---|---|---|
| 3.1 | Professora | Envie 30 moedas ao João | Operação "Efetivada" em **Operações** | [ ] |
| 3.2 | Admin | Estorne esse envio | Original "Estornada" e novo "Estorno" com o número do original | [ ] |
| 3.3 | João e professora | Abram o extrato | Linha "Estorno" nos dois e saldos corrigidos | [ ] |
| 3.4 | Admin | Veja a operação estornada | Sem botão **Estornar** | [ ] |
| 3.5 | João | Resgate "Café expresso" (resgate **C**) | Operação "Pendente" | [ ] |
| 3.6 | Admin | Estorne C | Moedas de volta; em **Compras**, C está "Cancelado" | [ ] |
| 3.7 | Admin | Veja as operações de A e B | A "Efetivada", B "Cancelada", ambas sem **Estornar** | [ ] |
| 3.8 | Professora | Acesse http://localhost:8080/operacoes | Acesso negado | [ ] |

### Estorno sem saldo

| # | Quem | Passos | Resultado esperado | OK |
|---|---|---|---|---|
| 3.9 | Professora | Envie 50 moedas à Maria | Envio aceito | [ ] |
| 3.10 | Maria | Resgate "Combo lanche" (60) e "Café expresso" (30) | Sobram menos de 50 moedas | [ ] |
| 3.11 | Admin | Estorne o envio de 50 | Recusa: "Estorno não permitido"; o envio continua "Efetivada" | [ ] |

## 4. Expiração do cupom

A tarefa que expira cupons roda de hora em hora. Para testar sem esperar:

1. Faça um resgate novo e anote o código.
2. Vença o cupom no banco, trocando o código no comando:

```bash
docker compose exec mysql mysql -umoeda -pmoeda123 moedaestudantil \
  -e "update troca_vantagem set data_expiracao = now() - interval 1 day where codigo = 'MOE-XXXX-XXXX'"
```

3. Antes de a tarefa rodar, a empresa tenta confirmar o código: o sistema recusa porque o prazo terminou.
4. Desligue a aplicação e ligue com intervalo de 30 segundos:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--app.resgate.expiracao-ms=30000
```

5. Depois de uns 30 segundos, confira:

| # | Onde | Resultado esperado | OK |
|---|---|---|---|
| 4.1 | Extrato do aluno | "Expirado", sem botão **Cancelar** e sem devolução de moedas | [ ] |
| 4.2 | **Operações** | Situação "Expirada", sem botão **Estornar** | [ ] |

## 5. Testes automatizados

Com o Docker ligado:

```bash
./mvnw test
```

Esperado: `BUILD SUCCESS`. Os testes das três funcionalidades estão em `PadroesLab05Tests`. Eles usam um banco descartável e não alteram os seus dados.

## Depois dos testes

Em **Configurações**, volte para 1000 moedas, 30 dias e limite 1000.

## Roteiro curto para a apresentação

Com pouco tempo, mostre: **1.2**, **2.3**, **2.4**, **2.6**, **3.2** e **3.6**. O 3.6 mostra os padrões juntos: o comando usa o State para cancelar e devolver as moedas.
