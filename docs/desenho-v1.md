# Desenho da versão 1

Mod só de servidor para NeoForge 26.1.2 (ATM11). Gera o terreno antes de o jogador chegar e para quando o servidor aperta. Nada foi programado ainda.

## O que as medições mandam fazer
Feitas no ATM10, com 100 vacas de carga:

| Threads gerando | Tick parado | Tick gerando | Chunks em ~1 min |
|---|---|---|---|
| 2 | ~20 ms | ~21 ms | 1.411 |
| 4 | ~20 ms | ~26 ms | 2.659 |
| 6 | ~19 ms | ~34 ms, com picos acima de 50 | 3.243 |

- Gerar devagar quase não pesa. Gerar no máximo pesa, então a velocidade precisa mudar sozinha.
- Houve congelamentos de 3 e 6 segundos com 4 e 2 threads. A suspeita é memória cheia, ainda sem prova. Por isso o freio olha memória também.

## Como funciona
Uma vez por segundo, o mod faz três coisas.

**1. Freio: decide quantos chunks podem estar em geração ao mesmo tempo**

| Situação | O que faz |
|---|---|
| Tick médio abaixo de 35 ms | Aumenta 1 |
| Entre 35 e 45 ms | Mantém |
| Acima de 45 ms | Corta pela metade |
| Um tick acima de 200 ms | Para por 10 s |
| Memória acima de 85% depois da limpeza (GC) | Para até baixar de 75% |

Começa em 2 e vai até 32. Todos os números ficam no arquivo de configuração.

**2. Cone: escolhe os chunks à frente de quem viaja**
- Viajando = deslocamento real acima de 4 m/s nos últimos 5 s. Quem anda em círculos não conta.
- Comprimento: 30 s de viagem. De elytra, uns 60 chunks; correndo, uns 10.
- Largura: a da visão do jogador perto dele, mais estreita longe.
- Se a geração não acompanha, estreita o cone. Melhor um corredor pronto do que uma área larga pela metade.

**3. Tempo ocioso: quando ninguém viaja**
- Completa o terreno em anéis em volta de cada jogador, até 64 chunks (1 km).
- Usa no máximo 4 chunks por vez e só com o tick abaixo de 30 ms.

**Ordem da fila:** primeiro o que o jogador vai alcançar antes. Cada jogador tem a mesma cota, para um voando não tomar tudo.

## Cuidados
- **Não liga mobs nem máquinas** nos chunks gerados: a 26.1.2 tem um tipo de pedido que só carrega. Assim que o chunk fica pronto, o mod o solta.
- **Disco:** para com menos de 10 GB livres e respeita a borda do mundo. Um chunk ocupa uns 20 KB.
- **Compatibilidade:** usa o sistema normal do jogo, então deve funcionar com C2ME e com dimensões de mods. Falta testar.
- **Pausa se o Chunky estiver rodando**, para os dois não disputarem.

## Comandos
- `status`: velocidade atual, motivo do freio e quantos chunks já estavam prontos quando alguém chegou.
- `pause` e `resume`.
- Modo de simulação na configuração: calcula tudo e não gera nada. Serve para testar no servidor de vocês sem risco.

## O que fica para depois
Aprender os caminhos de cada jogador, versão Fabric para o vanilla e otimizar YUNG's e TerraBlender.

## O que ele não resolve
Quatro pessoas de elytra para lados diferentes pedem ~160 chunks/s. O servidor faz uns 35 com o SuperChunk no ATM10. O mod garante o corredor à frente de cada um, não a visão inteira.

## Como saberemos se funcionou
Teste no ATM11 com jogador simulado, com e sem o mod, no mesmo trajeto:
1. Correndo: pelo menos 95% dos chunks prontos antes de o jogador chegar.
2. De elytra, uma pessoa: corredor de 5 chunks de largura sempre pronto.
3. Tick médio no máximo 5 ms acima do mesmo teste sem o mod.
4. Uma hora ocioso sem nenhum congelamento novo acima de 1 s.

## Ordem de construção
1. Algoritmo puro, sem Minecraft, testado com trajetos simulados.
2. Ligação com o NeoForge 26.1.2 e o comando `status`, em modo de simulação.
3. Geração de verdade e testes no ATM11 com C2ME.

## Nome
- **Outrider** (o batedor que cavalga à frente). Minha escolha.
- **Headway** (avanço, vantagem).
- **Groundwork** (preparar o terreno).

Nenhum dos três endereços está em uso no Modrinth. Falta conferir no CurseForge.
