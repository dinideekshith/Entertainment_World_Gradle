<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>Entertainment World™ — The Complete Entertainment Business Platform</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/tailwind-bundle.css" />
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/home-light.css" />
    <style>
        html { scroll-behavior: smooth; }
        #ew-rope-stars-canvas {
            position: fixed;
            inset: 0;
            width: 100%;
            height: 100%;
            z-index: 0;
            pointer-events: none;
        }
    </style>
</head>
<body class="bg-white text-slate-900 antialiased">
    <div id="top" class="relative min-h-screen text-slate-900">
        <div class="relative z-10">
            <jsp:include page="/WEB-INF/jsp/includes/navbar.jsp" />

            <main>
                <jsp:include page="/WEB-INF/jsp/includes/hero-slider.jsp" />
                <jsp:include page="/WEB-INF/jsp/includes/workspace-dashboards.jsp" />
                <jsp:include page="/WEB-INF/jsp/includes/how-it-works-roles.jsp" />
                <jsp:include page="/WEB-INF/jsp/includes/stats-testimonials.jsp" />
            </main>

            <jsp:include page="/WEB-INF/jsp/includes/footer-modals.jsp" />
        </div>
    </div>

    <script src="${pageContext.request.contextPath}/js/ew-unified-rope-bg.js"></script>
    <script src="${pageContext.request.contextPath}/js/home-jsp.js"></script>
</body>
</html>
