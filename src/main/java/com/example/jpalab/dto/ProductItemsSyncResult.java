package com.example.jpalab.dto;

/**
 * Тема 36 (Collection synchronization from DTO): результат
 * синхронизации коллекции Product.items с входным списком DTO.
 *
 * @param created — создано новых элементов (DTO без id);
 * @param updated — обновлено существующих элементов (DTO с id
 *                  элемента, принадлежащего синхронизируемому Product);
 * @param deleted — удалено элементов, отсутствующих во входном
 *                  списке (orphanRemoval);
 * @param ignored — проигнорировано DTO с id чужого (другого Product)
 *                  или несуществующего элемента (не применены).
 */
public record ProductItemsSyncResult(int created, int updated, int deleted, int ignored) {
}
