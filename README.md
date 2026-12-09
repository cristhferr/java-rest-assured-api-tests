# Testes de API com Java e Rest-Assured

Projeto-base independente para criar testes automatizados da API de produtos usando Java, Maven, JUnit 5 e Rest-Assured. O Selenium fica voltado aos testes de interface; para as chamadas HTTP deste projeto, a biblioteca utilizada e Rest-Assured.

## Requisitos

- JDK 17 ou superior
- Maven 3.8 ou superior
- Acesso a uma conta de teste da API

## Configuracao

O endereco padrao e `https://northwind-test-platform.vercel.app/api/v1`. Para usar outra URL, configure `API_BASE_URL`. As credenciais sao lidas de variaveis de ambiente e nunca devem ser salvas no codigo ou no repositorio.

No PowerShell:

```powershell
$env:API_EMAIL = "seu-usuario-de-teste"
$env:API_PASSWORD = "sua-senha-de-teste"
$env:API_BASE_URL = "https://northwind-test-platform.vercel.app/api/v1"
mvn test
```

`API_BASE_URL` e opcional quando a URL padrao for usada. `API_EMAIL` e `API_PASSWORD` sao obrigatorias para executar os testes, pois a classe-base autentica e reutiliza o token nas requisicoes.

## Cenário inicial

`ProductsApiTest` autentica e valida a listagem paginada de produtos. `CartApiTest` valida a adicao e listagem de produtos, a atualizacao de quantidade por PATCH, a remocao de itens, a limpeza total do carrinho, a preservacao do estoque e a rejeicao de quantidade acima do estoque. O teste de limpeza total só prossegue se o carrinho estiver vazio no início; execute os testes somente com uma conta de teste isolada.

Os cenarios novos que criarem, alterarem ou excluirem dados devem usar dados de teste unicos e fazer a limpeza dos registros criados. Execute testes que alteram dados apenas em ambiente isolado de teste, nunca em producao.

## Executar

Na raiz deste projeto:

```powershell
mvn test
```

## GitHub Actions

O workflow `API Tests` executa os testes em cada push e também pode ser iniciado manualmente pela aba **Actions**. Configure `API_EMAIL` e `API_PASSWORD` como repository secrets em **Settings > Secrets and variables > Actions**. O workflow usa Java 17 e a URL padrão da API.

A documentacao da API esta disponivel em [Swagger](https://northwind-test-platform.vercel.app/api-docs).
