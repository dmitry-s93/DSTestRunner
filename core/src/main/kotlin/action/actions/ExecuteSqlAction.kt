/* Copyright 2023 DSTestRunner Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package action.actions

import action.ActionData
import action.ActionResult
import action.BaseAction
import action.parameters
import action.runAction
import config.DatabaseListConfig
import config.Localization
import storage.ValueStorage
import utils.ResourceUtils
import java.sql.DriverManager


class ExecuteSqlAction(private val databaseName: String) : BaseAction() {
    var sql: String? = null
    var sqlFile: String? = null
    var resultAlias: String? = null
    private var result: String? = null
    private var updateCount: Int? = null
    private var sqlFileParameters: HashMap<String, String> = HashMap()

    override fun getName(): String {
        return Localization.get("ExecuteSqlAction.DefaultName", databaseName)
    }

    override fun perform(): ActionResult {
        if (sql == null && sqlFile != null)
            sql = ResourceUtils().getResourceByName("sql/$sqlFile")
        if (sql.isNullOrEmpty())
            return broke(Localization.get("ExecuteSqlAction.SqlQueryIsEmpty"))

        if (!sqlFile.isNullOrEmpty()) {
            sqlFileParameters.forEach {
                sql = sql!!.replace("{${it.key}}", it.value)
            }
        } else {
            sql = ValueStorage.replace(sql!!)
        }

        val database = DatabaseListConfig.getDatabase(databaseName)
            ?: return broke(Localization.get("ExecuteSqlAction.DatabaseNotFoundInConfig", databaseName))

        val connection = DriverManager.getConnection(
            database.getUrl(),
            database.getUsername(),
            database.getPassword()
        )
        val statement = connection.createStatement()
        statement.execute(sql)

        updateCount = statement.updateCount

        if (resultAlias != null) {
            val resultSet = statement.resultSet
            if (resultSet != null && resultSet.next()) {
                result = resultSet.getString(1)
                ValueStorage.setValue(resultAlias!!, result.toString())
            } else {
                return broke(Localization.get("ExecuteSqlAction.SqlQueryReturnedNoResults"))
            }
        }
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        val fileParameters = sqlFileParameters.entries.associate { it.key to it.value }
        return parameters {
            "database" to databaseName
            "sql" to sql
            "result" to result
            "updateCount" to updateCount?.takeIf { it != -1 }
        } + fileParameters
    }

    /**
     * Specifies the parameter to replace in the sql file
     */
    fun sqlFileParameter(param: String, value: String) {
        sqlFileParameters[param] = ValueStorage.replace(value)
    }
}

/**
 * Executes an SQL query on the database [databaseName]
 *
 * @param databaseName the name of the database from the configuration
 * @param function the block that configures the action before it runs
 */
fun executeSql(databaseName: String, function: (ExecuteSqlAction.() -> Unit)? = null): ActionData {
    return runAction(ExecuteSqlAction(databaseName), function)
}
