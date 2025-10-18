INSERT INTO inventory_items(sku, available, reserved, version)
VALUES
    ('SKU-1', 100, 0, 0)
    ON CONFLICT (sku) DO NOTHING;

INSERT INTO inventory_items(sku, available, reserved, version)
VALUES
    ('SKU-2', 50, 0, 0)
    ON CONFLICT (sku) DO NOTHING;