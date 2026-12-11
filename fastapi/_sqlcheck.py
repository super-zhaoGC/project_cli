from sqlalchemy import select
from sqlalchemy.dialects import mysql
from app.modules.menu.model import Menu
from app.modules.role.model import RoleMenu
from app.modules.user.model import UserRole

stmt = (
    select(Menu)
    .outerjoin(RoleMenu, RoleMenu.menu_id == Menu.menu_id)
    .outerjoin(UserRole, RoleMenu.role_id == UserRole.role_id)
    .where(UserRole.user_id == 5)
    .order_by(Menu.menu_sort)
)
print("=== 生成的 SQL ===")
print(stmt.compile(dialect=mysql.dialect(), compile_kwargs={"literal_binds": True}))
print()
print("=== FROM 子句对象 ===")
print("FROM 实体:", list(stmt.get_final_froms()))
