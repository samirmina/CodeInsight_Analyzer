package com.codeinsight.analyzer.api.routes

import com.codeinsight.analyzer.api.repository.AnalysisRepository
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

private val repository = AnalysisRepository()

fun Routing.reportRoutes() {
    route("/api/v1/reports") {
        
        get {
            val ids = repository.get_all_analysis_ids()
            val summaries = ids.mapNotNull { id ->
                val report = repository.get_analysis_report(id)
                if (report != null) {
                    mapOf(
                        "id" to id,
                        "projectName" to report.projectName,
                        "issues" to report.summary.criticalIssues + report.summary.majorIssues,
                        // Timestamp might not be in summary, so we use current time as fallback or fetch from result meta
                        "timestamp" to (repository.get_analysis_result(id)?.timestamp ?: "Unknown")
                    )
                } else null
            }
            call.respond(summaries)
        }
        
        get("/{id}") {
            val id = call.parameters["id"]
            if (id == null) {
                call.respond(HttpStatusCode.BadRequest, "Missing report ID")
                return@get
            }

            val report = repository.get_analysis_report(id)
            if (report != null) {
                call.respond(report)
            } else {
                call.respond(HttpStatusCode.NotFound, "Report not found")
            }
        }

        delete("/{id}") {
            val id = call.parameters["id"]
            if (id == null) {
                call.respond(HttpStatusCode.BadRequest, "Missing report ID")
                return@delete
            }

            if (repository.delete_analysis(id)) {
                call.respond(HttpStatusCode.OK, "Report deleted")
            } else {
                call.respond(HttpStatusCode.NotFound, "Report not found")
            }
        }
    }
}
