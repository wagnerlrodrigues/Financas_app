package com.example.util

import com.example.data.model.FinancialAnalysis
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

object LocalFinanceAdvisor {

    private val currencyFormatter = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"))

    fun generateInsights(a: FinancialAnalysis, prompt: String? = null): String {
        val sb = StringBuilder()
        
        sb.append("### 📊 Diagnóstico Estruturado - ${a.monthName}\n\n")

        // 1. Resposta Específica à Pergunta do Usuário
        if (!prompt.isNullOrBlank()) {
            sb.append("#### 🎯 Resposta Direta para a sua Pergunta\n")
            when {
                prompt.contains("Economizar", ignoreCase = true) || prompt.contains("cortes", ignoreCase = true) -> {
                    sb.append("Para otimizar seu orçamento e economizar mais em **${a.monthName}**:\n")
                    if (a.topSpendingCategories.isNotEmpty()) {
                        sb.append("- Concentre-se nas suas maiores categorias de gasto: **${a.topSpendingCategories.joinToString(", ")}**.\n")
                    }
                    if (a.variableExpensesTotal > 0) {
                        sb.append("- Seus gastos variáveis atuais somam **${currencyFormatter.format(a.variableExpensesTotal)}**. Uma redução de 15% nestas categorias geraria uma economia imediata de **${currencyFormatter.format(a.variableExpensesTotal * 0.15)}** por mês.\n")
                    }
                    sb.append("- Aplique a regra **50/30/20**: 50% para necessidades fixas, 30% para desejos pessoais e 20% para metas e reserva.\n\n")
                }
                prompt.contains("Faturas", ignoreCase = true) || prompt.contains("cartão", ignoreCase = true) -> {
                    sb.append("Análise do uso dos seus cartões de crédito:\n")
                    sb.append("- Gastos em cartões neste período: **${currencyFormatter.format(a.totalCreditCardSpending)}**.\n")
                    if (a.totalCreditCardLimit > 0) {
                        sb.append("- Utilização do limite total: **${String.format("%.1f%%", a.cardUsagePercentage * 100)}** do limite de ${currencyFormatter.format(a.totalCreditCardLimit)}.\n")
                    }
                    sb.append("- Compras parceladas ativas: **${a.activeInstallmentsCount}** parcelamentos.\n")
                    sb.append("- **Dica de Ouro:** Dê preferência a fazer compras no cartão logo no dia seguinte ao fechamento da fatura para ter até 40 dias para pagar sem juros.\n\n")
                }
                prompt.contains("Metas", ignoreCase = true) || prompt.contains("aportes", ignoreCase = true) -> {
                    sb.append("Análise para Aceleração das suas Metas:\n")
                    sb.append("- Saldo Líquido do Mês: **${currencyFormatter.format(a.netBalance)}** (Taxa de Poupança de **${String.format("%.0f%%", a.savingsRate)}**).\n")
                    if (a.netBalance > 0) {
                        val recommendedDeposit = a.netBalance * 0.6
                        sb.append("- Sugestão de aporte: Destine **${currencyFormatter.format(recommendedDeposit)}** (60% do saldo positivo) diretamente para os seus cofrinhos/metas e mantenha o restante como margem de liquidez.\n")
                    } else {
                        sb.append("- No momento o seu saldo mensal está neutro ou negativo. Elimine despesas supérfluas para voltar a ter sobra para aportes.\n")
                    }
                    sb.append("\n")
                }
                else -> {
                    sb.append("Com base nos dados reais do seu aplicativo, analisamos suas receitas, despesas, cartões e parcelamentos para responder à sua consulta:\n\n")
                }
            }
        }

        // 2. Visão Geral de Saúde Financeira
        sb.append("#### 🏥 Saúde Financeira\n")
        val healthStatus = when {
            a.savingsRate > 20 -> "Excelente! Você está poupando uma fatia saudável da sua renda (${String.format("%.0f%%", a.savingsRate)}%)."
            a.savingsRate > 5 -> "Bom. Você está no caminho certo, mas pode otimizar despesas variáveis para aumentar a poupança."
            a.netBalance >= 0 -> "Atenção. Seu saldo está positivo, mas a margem de segurança é reduzida."
            else -> "Crítico. Suas despesas superaram suas receitas este mês."
        }
        sb.append("- $healthStatus\n")
        sb.append("- **Receitas Totais:** ${currencyFormatter.format(a.totalIncome)} (Realizado: ${currencyFormatter.format(a.realizedIncome)}, A Receber: ${currencyFormatter.format(a.pendingIncome)}).\n")
        sb.append("- **Despesas Totais:** ${currencyFormatter.format(a.totalExpense)} (Fixas/Compromissos: ${currencyFormatter.format(a.fixedExpensesTotal)}, Variáveis: ${currencyFormatter.format(a.variableExpensesTotal)}).\n")
        sb.append("- **Saldo Disponível Real:** ${currencyFormatter.format(a.realAvailableBalance)} (Livre de obrigações imediatas).\n")
        sb.append("- **Comprometimento da Renda:** ${String.format("%.1f%%", a.incomeCommitmentRate * 100)} em gastos fixos e parcelas.\n\n")

        // 3. Análise de Padrões e Categorias
        sb.append("#### 📈 Categorias e Orçamentos\n")
        val trendText = if (a.expenseTrendPercent > 0.05) {
            "Seus gastos estão **${String.format("%.0f%%", a.expenseTrendPercent * 100)} acima** da sua média dos últimos meses. Revise custos variáveis."
        } else if (a.expenseTrendPercent < -0.05) {
            "Parabéns! Você reduziu seus gastos em **${String.format("%.0f%%", abs(a.expenseTrendPercent) * 100)}** comparado à média histórica."
        } else {
            "Seus gastos estão estáveis dentro da sua média histórica."
        }
        sb.append("- $trendText\n")
        
        if (a.budgetAlerts.isNotEmpty()) {
            sb.append("- **Alertas de Orçamento:** ${a.budgetAlerts.joinToString(", ")}.\n")
        }
        
        val topCat = a.categorySummaries.firstOrNull()
        if (topCat != null) {
            sb.append("- Maior categoria de consumo: **${topCat.category}**, totalizando **${currencyFormatter.format(topCat.total)}** (${String.format("%.0f%%", topCat.percentage * 100)} dos gastos).\n\n")
        }

        // 4. Cartão e Compromissos Futuros
        sb.append("#### 💳 Cartão de Crédito & Futuro\n")
        if (a.cardUsagePercentage > 0.7) {
            sb.append("- **Atenção:** Você comprometeu ${String.format("%.0f%%", a.cardUsagePercentage * 100)} do seu limite total de cartão. Evite novas parcelas.\n")
        }
        sb.append("- Você possui **${a.activeInstallmentsCount}** compras parceladas em andamento.\n")
        sb.append("- O próximo mês já inicia com **${currencyFormatter.format(a.nextMonthEstimatedExpense)}** em compromissos previamente assumidos.\n\n")

        // 5. Dicas Práticas e Recomendações
        sb.append("#### 💡 Dicas e Lógica Financeira\n")
        val tips = mutableListOf<String>()
        
        if (a.realAvailableBalance < 300 && a.totalIncome > 0) {
            tips.add("Seu saldo líquido livre está reduzido. Adie novas compras não essenciais até a liquidação das pendências do mês.")
        }
        
        if (a.incomeCommitmentRate > 0.5) {
            tips.add("Mais de 50% da sua renda está comprometida com custos fixos e parcelas. Evite parcelamentos longos antes de quitar os existentes.")
        }
        
        val overBudget = a.categorySummaries.filter { it.isOverBudget }
        if (overBudget.isNotEmpty()) {
            tips.add("Você ultrapassou o limite nas categorias: ${overBudget.joinToString { it.category }}. Rebalanceie cortando em Lazer ou Compras.")
        }
        
        if (a.savingsRate < 10 && a.totalIncome > 0) {
            tips.add("Busque guardar ao menos 10% da sua renda mensal assim que ela entrar, tratando a poupança como um compromisso fixo.")
        }

        if (tips.isEmpty()) {
            tips.add("Excelente controle financeiro! Mantenha o acompanhamento contínuo e fortaleça sua reserva de emergência.")
        }
        
        tips.forEach { sb.append("- $it\n") }

        return sb.toString()
    }
}
