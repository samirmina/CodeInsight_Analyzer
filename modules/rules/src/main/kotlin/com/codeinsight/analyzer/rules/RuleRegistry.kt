package com.codeinsight.analyzer.rules

/**
 * Registry for managing available rules.
 */
class RuleRegistry {
    
    private val rulesByName = mutableMapOf<String, Rule>()
    
    fun register(rule: Rule) {
        rulesByName[rule.id] = rule
    }
    
    fun getRule(id: String): Rule? = rulesByName[id]
    
    fun getAllRules(): Collection<Rule> = rulesByName.values
    
    fun enableRule(id: String): Boolean = rulesByName.containsKey(id)
    
    fun disableRule(id: String): Boolean {
        return rulesByName.remove(id) != null
    }
}
