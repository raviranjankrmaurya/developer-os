'use client';

import { type ReactNode, useCallback, useEffect, useState } from 'react';
import { Pencil, Plus, Trash2, X } from 'lucide-react';
import { api, ApiError } from '@/lib/api';
import { Alert, Button, Card, CardHeader, EmptyState, Field, Select, Spinner, TextArea, TextInput } from './ui';

export type FieldDef<T> = {
  name: Extract<keyof T, string>;
  label: string;
  type: 'text' | 'textarea' | 'date' | 'number' | 'checkbox' | 'select';
  required?: boolean;
  placeholder?: string;
  hint?: string;
  options?: { value: string; label: string }[];
  wide?: boolean;
  min?: number;
  max?: number;
};

export type Column<T> = {
  label: string;
  render: (item: T) => ReactNode;
  className?: string;
};

type Props<T extends { id?: string }> = {
  title: string;
  subtitle: string;
  endpoint: string;
  fields: FieldDef<T>[];
  columns: Column<T>[];
  emptyTitle: string;
  emptyBody: string;
  makeBlank: () => Partial<T>;
  itemLabel: (item: T) => string;
  /** Some endpoints return a page envelope instead of a bare array. */
  unwrap?: (data: unknown) => T[];
};

type Values = Record<string, unknown>;

function toValues<T extends { id?: string }>(item: Partial<T>, fields: FieldDef<T>[]): Values {
  const values: Values = {};
  for (const field of fields) {
    const raw = (item as Values)[field.name];
    values[field.name] = field.type === 'checkbox' ? Boolean(raw) : raw ?? (field.type === 'number' ? 0 : '');
  }
  return values;
}

export function ListEditor<T extends { id?: string }>({
  title,
  subtitle,
  endpoint,
  fields,
  columns,
  emptyTitle,
  emptyBody,
  makeBlank,
  itemLabel,
  unwrap,
}: Props<T>) {
  const [items, setItems] = useState<T[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [values, setValues] = useState<Values>({});
  const [open, setOpen] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await api<unknown>(endpoint);
      setItems(unwrap ? unwrap(data) : (data as T[]));
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not load this section.');
    } finally {
      setLoading(false);
    }
  }, [endpoint, unwrap]);

  useEffect(() => {
    void load();
  }, [load]);

  const startCreate = () => {
    setEditingId(null);
    setValues(toValues(makeBlank() as Partial<T>, fields));
    setOpen(true);
    setError(null);
  };

  const startEdit = (item: T) => {
    setEditingId(item.id ?? null);
    setValues(toValues(item, fields));
    setOpen(true);
    setError(null);
  };

  const close = () => {
    setOpen(false);
    setEditingId(null);
    setValues({});
  };

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      const body = JSON.stringify(values);
      if (editingId) {
        await api<T>(`${endpoint}/${editingId}`, { method: 'PUT', body });
      } else {
        await api<T>(endpoint, { method: 'POST', body });
      }
      close();
      await load();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not save this entry.');
    } finally {
      setSaving(false);
    }
  };

  const remove = async (item: T) => {
    if (!item.id) return;
    if (!window.confirm(`Delete "${itemLabel(item)}"? This cannot be undone.`)) return;
    setError(null);
    try {
      await api<void>(`${endpoint}/${item.id}`, { method: 'DELETE' });
      await load();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Could not delete this entry.');
    }
  };

  return (
    <Card>
      <CardHeader
        title={title}
        subtitle={subtitle}
        action={
          <Button onClick={startCreate} variant={open ? 'ghost' : 'primary'}>
            <Plus size={15} aria-hidden /> Add
          </Button>
        }
      />

      {error ? (
        <div className="card-body" style={{ paddingBottom: 0 }}>
          <Alert>{error}</Alert>
        </div>
      ) : null}

      {open ? (
        <form className="card-body" onSubmit={submit}>
          <div className="grid-2">
            {fields.map((field) => {
              const value = values[field.name];
              const common = {
                id: `field-${field.name}`,
                required: field.required,
                placeholder: field.placeholder,
              };
              return (
                <Field key={field.name} label={field.label} hint={field.hint} wide={field.wide}>
                  {field.type === 'textarea' ? (
                    <TextArea
                      {...common}
                      value={String(value ?? '')}
                      onChange={(e) => setValues((v) => ({ ...v, [field.name]: e.target.value }))}
                    />
                  ) : field.type === 'select' ? (
                    <Select
                      {...common}
                      value={String(value ?? '')}
                      options={field.options ?? []}
                      onChange={(e) => setValues((v) => ({ ...v, [field.name]: e.target.value }))}
                    />
                  ) : field.type === 'checkbox' ? (
                    <label className="checkbox">
                      <input
                        id={common.id}
                        type="checkbox"
                        checked={Boolean(value)}
                        onChange={(e) => setValues((v) => ({ ...v, [field.name]: e.target.checked }))}
                      />
                      {field.placeholder ?? 'Enabled'}
                    </label>
                  ) : (
                    <TextInput
                      {...common}
                      type={field.type}
                      min={field.min}
                      max={field.max}
                      value={String(value ?? '')}
                      onChange={(e) =>
                        setValues((v) => ({
                          ...v,
                          [field.name]: field.type === 'number' ? Number(e.target.value) : e.target.value,
                        }))
                      }
                    />
                  )}
                </Field>
              );
            })}
          </div>
          <div className="row" style={{ marginTop: 'var(--s-5)' }}>
            <Button type="submit" loading={saving}>
              {editingId ? 'Save changes' : 'Create'}
            </Button>
            <Button type="button" variant="ghost" onClick={close}>
              <X size={15} aria-hidden /> Cancel
            </Button>
          </div>
        </form>
      ) : null}

      {loading ? (
        <Spinner label="Loading" />
      ) : items.length === 0 && !open ? (
        <div className="card-body">
          <EmptyState
            title={emptyTitle}
            body={emptyBody}
            action={
              <Button onClick={startCreate} variant="ghost">
                <Plus size={15} aria-hidden /> Add the first entry
              </Button>
            }
          />
        </div>
      ) : items.length > 0 ? (
        <div className="table-wrap" style={{ marginTop: 'var(--s-4)' }}>
          <table className="table">
            <thead>
              <tr>
                {columns.map((column) => (
                  <th key={column.label} className={column.className}>
                    {column.label}
                  </th>
                ))}
                <th className="num">Actions</th>
              </tr>
            </thead>
            <tbody>
              {items.map((item) => (
                <tr key={item.id}>
                  {columns.map((column) => (
                    <td key={column.label} className={column.className}>
                      {column.render(item)}
                    </td>
                  ))}
                  <td>
                    <div className="table-actions">
                      <button
                        type="button"
                        className="icon-btn"
                        aria-label={`Edit ${itemLabel(item)}`}
                        onClick={() => startEdit(item)}
                      >
                        <Pencil size={15} aria-hidden />
                      </button>
                      <button
                        type="button"
                        className="icon-btn danger"
                        aria-label={`Delete ${itemLabel(item)}`}
                        onClick={() => remove(item)}
                      >
                        <Trash2 size={15} aria-hidden />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : null}
    </Card>
  );
}
