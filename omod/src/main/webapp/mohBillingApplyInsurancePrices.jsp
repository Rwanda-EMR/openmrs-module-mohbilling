<%@ include file="/WEB-INF/template/include.jsp"%>
<%@ include file="/WEB-INF/view/module/mohbilling/templates/header.jsp"%>
<%@ include file="templates/mohBillingLocalHeader.jsp"%>

<openmrs:require privilege="Add Billable Service" otherwise="/login.htm" redirect="/module/mohbilling/insurance.list" />

<h2>Apply Insurance Prices</h2>

<p>
	<a href="insurance.list">View Current Insurances</a>
	|
	<a href="billableService.list?insuranceId=${insurance.insuranceId}">View Billable Services</a>
</p>

<b class="boxHeader">Target insurance</b>
<div class="box">
	<table width="100%">
		<tr>
			<td>Insurance Name</td>
			<td>: <b>${insurance.name}</b></td>
			<td>Category</td>
			<td>: <b>${insurance.category}</b></td>
		</tr>
	</table>
</div>
<br/>

<b class="boxHeader">Copy prices from an insurance in the same category</b>
<div class="box">
	<p>
		This copies <b>Maxima To Pay</b> from the selected insurance to
		<b>${insurance.name}</b> for every active billable service that uses the
		same facility service. Only insurances in category
		<b>${insurance.category}</b> are listed.
	</p>

	<c:if test="${empty sourceInsurances}">
		<p>No other insurance in this category was found.</p>
	</c:if>

	<c:if test="${not empty sourceInsurances}">
		<form method="post" action="applyInsurancePrices.form" onsubmit="return confirm('Copy prices from the selected insurance to ${insurance.name}?');">
			<input type="hidden" name="insuranceId" value="${insurance.insuranceId}" />
			<input type="hidden" name="apply" value="true" />
			<table>
				<tr>
					<td>Source insurance</td>
					<td>
						<select name="sourceInsuranceId" required="required">
							<option value="">Select insurance</option>
							<c:forEach items="${sourceInsurances}" var="source">
								<option value="${source.insuranceId}">${source.name} (${source.category})</option>
							</c:forEach>
						</select>
					</td>
				</tr>
				<tr>
					<td></td>
					<td><input type="submit" value="Apply prices" /></td>
				</tr>
			</table>
		</form>
	</c:if>
</div>

<%@ include file="/WEB-INF/view/module/mohbilling/templates/footer.jsp"%>
