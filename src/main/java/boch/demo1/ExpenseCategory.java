package boch.demo1;

public enum ExpenseCategory {
    ПРОДУКТЫ("Продукты"),
    ТРАНСПОРТ("Транспорт"),
    РАЗВЛЕЧЕНИЯ("Развлечения"),
    ЗДОРОВЬЕ("Здоровье"),
    ОБРАЗОВАНИЕ("Образование"),
    ОДЕЖДА("Одежда"),
    КОММУНАЛЬНЫЕ_УСЛУГИ("Коммунальные услуги"),
    РЕСТОРАНЫ("Рестораны и кафе"),
    СПОРТ("Спорт"),
    СВЯЗЬ("Связь и интернет"),
    ПОДАРКИ("Подарки"),
    ПРОЧЕЕ("Прочее");

    private final String displayName;

    ExpenseCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}