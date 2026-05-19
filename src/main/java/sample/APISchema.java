package sample;

import io.restassured.RestAssured;
import io.restassured.response.Response;

import java.util.List;

public class APISchema {

	public static void main(String[] args) {
		// Example: perform a GET request and print status and response body
		// Using a public test API (JSONPlaceholder). Replace URL/path as needed.
		RestAssured.baseURI = "https://api.restful-api.dev/objects";
		try {
			 Response resp = RestAssured.given()
				.header("Accept", "application/json")
				.when()
				.get();

			System.out.println("HTTP Status: " + resp.getStatusCode());
			System.out.println("Response body:\n" + resp.getBody().asString());

			// read expected JSON paths from Excel
			String excel = "src/test/resources/data/APIValidation.xlsx";
			List<String> paths = ExcelUtils.getColumnValues(excel, "Sheet1", "Path");
			System.out.println(paths);

			// validate response nodes against the expected list (no values stored)
			String reportPath = "target/api-validation-report.csv";
			List<ResponseValidator.CheckResult> results = ResponseValidator.validateResponseNodesAgainstExcel(resp, paths, reportPath);

			long pass = results.stream().filter(r -> r.present).count();
			long fail = results.size() - pass;
			System.out.println("Validation complete. PASS=" + pass + " FAIL=" + fail + " Report=" + reportPath);

		} catch (Exception e) {
			System.err.println("Request failed: " + e.getMessage());
			e.printStackTrace(System.err);
		}

		// call Excel reader (filesystem path) - kept for backward compatibility
		// ExcelUtils.readExcel("src/test/resources/data/APIValidation.xlsx", "Sheet1", "Path");
		
	}

}