async function loadFeaturedCourses() {
    const grid = document.getElementById('courseGrid');
    try {
        const data = await fetch(`${API_BASE}/course/search?page=0&size=8&sort=totalEnrollments,desc`).then(r => r.json());
        const courses = data?.result?.content || [];
        if (!courses.length) {
            grid.innerHTML = Api.emptyHtml('Chưa có khóa học nào.');
            return;
        }
        const esc = (s) => (window.Api && Api.escapeHtml ? Api.escapeHtml(s) : String(s || ''));
        grid.innerHTML = courses.map((c, i) => `
            <div class="course-card" onclick="location.href='course-detail.html?id=${encodeURIComponent(c.id)}'">
                <div class="course-thumb">
                    <img src="${esc(c.thumbnailUrl || 'https://via.placeholder.com/400x250?text=Course')}" alt="${esc(c.title)}">
                    ${i === 0 ? '<span class="course-badge hot">Bán chạy</span>' : (i === 1 ? '<span class="course-badge">Mới</span>' : '')}
                </div>
                <div class="course-body">
                    <div class="course-rating">
                        ${(c.totalReviews > 0 && c.averageRating > 0) ? `
                            <div class="stars">
                                ${Array(5).fill(0).map((_, idx) => `<i class="fas fa-star" style="color:${idx < Math.round(c.averageRating) ? '#d97706' : '#e2e8f0'}"></i>`).join('')}
                            </div>
                            <span class="score">${Number(c.averageRating).toFixed(1)}</span>
                            <span class="count">(${c.totalReviews} đánh giá) · ${c.totalEnrollments || 0} học viên</span>
                        ` : `
                            <span class="count">Chưa có đánh giá · ${c.totalEnrollments || 0} học viên</span>
                        `}
                    </div>
                    <h3 class="course-title">${esc(c.title)}</h3>
                    <div class="course-instructor">
                        <i class="fas fa-user-circle"></i> <span>${esc(c.instructorName || 'Giảng viên')}</span>
                    </div>
                    <div class="course-footer">
                        <span class="course-price ${!c.price ? 'free' : ''}">${c.price ? c.price.toLocaleString('vi-VN') + 'đ' : 'Miễn phí'}</span>
                        <div class="course-cart-btn"
                             data-id="${esc(c.id)}"
                             data-title="${esc(c.title || '')}"
                             data-price="${Number(c.price) || 0}"
                             data-thumb="${esc(c.thumbnailUrl || '')}"
                             data-instructor="${esc(c.instructorName || 'Giảng viên')}"><i class="fas fa-shopping-cart"></i></div>
                    </div>
                </div>
            </div>
        `).join('');

        grid.querySelectorAll('.course-cart-btn').forEach(btn => {
            btn.addEventListener('click', (e) => {
                e.stopPropagation();
                if (typeof addToCart === 'function') {
                    addToCart(btn.dataset.id, btn.dataset.title, Number(btn.dataset.price) || 0, btn.dataset.thumb, btn.dataset.instructor);
                }
            });
        });
    } catch (e) {
        console.error('Courses error:', e);
        grid.innerHTML = Api.errorHtml();
    }
}
